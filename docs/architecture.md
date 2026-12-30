## 인프라 아키텍처

### AWS 인프라 구성 요소

- RDS의 DB Subnet Group에는 두 AZ의 DB Private Subnet을 등록하되, DB 인스턴스는 AZ-A에 Single-AZ로 1개만 생성합니다. (DB Private Subnet B는 배치 후보이며 Standby 인스턴스 없음)
- EFS Mount Target은 App Private Subnet에 배치합니다. EFS는 Media 서비스의 사진 원본·썸네일 저장소이며, RDS 저장 공간이나 EC2의 부팅 디스크를 대체하지 않습니다.

| 구성 요소 | 수량 / 배치 | 역할 |
| --- | --- | --- |
| VPC | 1개 | 애플리케이션 인프라의 네트워크 영역 |
| Availability Zone | 2개 | 워커 노드를 두 AZ에 분산 배치 |
| Public Subnet | AZ별 1개, 총 2개 | ALB는 두 서브넷을 사용하고, Public NAT Gateway는 A에만 배치 |
| App Private Subnet | AZ별 1개, 총 2개 | EKS 워커 노드와 EFS Mount Target 배치 |
| DB Private Subnet | AZ별 1개, 총 2개 | RDS 전용 네트워크, 인터넷 기본 경로 없음 |
| Internet Gateway (IGW) | VPC에 1개 연결 | VPC와 인터넷 간 통신 경로 제공 |
| Application Load Balancer (ALB) | 두 Public Subnet을 사용하는 1개 | 사용자 요청을 프론트엔드와 백엔드로 전달 |
| NAT Gateway | Public Subnet A에 1개 | 두 App Private Subnet이 공유하는 외부 IPv4 통신 경로 |
| EKS Cluster | 1개 | Kubernetes 클러스터, Control Plane은 AWS 관리 |
| Managed Node Group | 1개, EC2 최소 2대 | 두 App Private Subnet에 걸쳐 워커 노드 운영 |
| 애플리케이션 | Frontend, Flight Record, Media, Weather의 Deployment 4개, 각각 복제본 2개 | 명시적인 노드·AZ 분산 배치 규칙은 미설정 |
| Amazon RDS | DB Private Subnet A에 Single-AZ 1개 | 백엔드 데이터 저장, Standby 없음 |
| Amazon EFS | 공유 파일 시스템 1개, Mount Target은 AZ별 1개 | Media Pod들이 EFS CSI Driver를 통해 사진 원본·썸네일 공유 |
| Amazon ECR | frontend / flight-record-service / media-service / weather-service 저장소 4개 | 배포 단위별 컨테이너 이미지 보관 |
| Argo CD | EKS 내부 `argocd` Namespace, Helm으로 설치 | Git의 `main:k8s/`를 같은 클러스터의 `flight-record` Namespace에 자동 동기화 |
| metrics-server | EKS Add-on | 노드·Pod의 CPU·메모리 사용량 제공 (`kubectl top`) |
| Fluent Bit | 노드마다 Pod 1개(DaemonSet), Helm으로 설치 | `flight-record` Namespace의 컨테이너 로그를 CloudWatch Logs로 전송 |
| CloudWatch Logs | 로그 그룹 2개, 7일 보존 | 컨테이너 로그와 EKS control plane 로그(audit·authenticator) 보관 |
| Open-Meteo | VPC 외부의 HTTPS API | Weather가 공항 좌표·시간대·날짜로 과거 날씨 조회 |

<br>

### 3 Tier 서브넷 분리

VPC(`10.50.0.0/16`) 안에 Public 2개, App Private 2개, DB Private 2개로 **총 6개 서브넷**을 구성합니다.
서브넷 분리만으로 VPC 내부 접근이 차단되지는 않으므로, RDS 보안 그룹에서 애플리케이션의 허용된 보안 그룹을 소스로 지정하고 DB 포트만 개방합니다.

| 용도 | AZ-A CIDR | AZ-B CIDR | 외부 통신 경로 |
| --- | --- | --- | --- |
| Public | 10.50.1.0/24 | 10.50.2.0/24 | IGW |
| App Private | 10.50.11.0/24 | 10.50.12.0/24 | 두 서브넷 모두 NAT Gateway A |
| DB Private | 10.50.21.0/24 | 10.50.22.0/24 | 인터넷 기본 경로 없음, VPC 로컬 경로 사용 |

<br>


### 주요 통신 흐름

1. **사용자 요청:** 사용자 → 인터넷 → IGW → ALB → Frontend / Backend Pod.
2. **데이터베이스:** 두 AZ의 Flight Record / Media Pod → 동일한 RDS Single-AZ 인스턴스 내 각 서비스 전용 DB.
3. **공유 파일:** Media Pod → 해당 AZ의 EFS Mount Target → 사진 원본·썸네일 파일.
4. **이미지 다운로드:** 두 AZ의 EKS 노드 → Public Subnet A의 공유 NAT Gateway → IGW → ECR 공개 엔드포인트. 이미지 레이어 다운로드에는 Amazon S3 접근도 필요합니다.
5. **날씨 조회:** 브라우저 → ALB(`/api/weather`) → Weather Pod → Public Subnet A의 공유 NAT Gateway → IGW → Open-Meteo HTTPS API. 캐시에 결과가 있으면 외부 호출을 생략합니다.
6. **배포 설정 조회:** Argo CD → 공유 NAT Gateway → IGW → GitHub. 가져온 `main:k8s/` 설정은 클러스터 내부 Kubernetes API를 통해 적용합니다. GitHub Actions가 EKS API에 직접 접속하지 않습니다.
7. **로그 전송:** 각 노드의 Fluent Bit → 공유 NAT Gateway → IGW → CloudWatch Logs.
8. **서비스 간 호출:** 탑승 기록을 삭제하면 Flight Record Pod → `media-service` Service → Media Pod 순서로 연결된 사진 삭제를 요청합니다(`DELETE /internal/photos`). 클러스터 내부 통신이며 Ingress에는 이 경로가 없습니다.
9. **기타 외부 통신:** 두 AZ의 노드 또는 Pod → Public Subnet A의 공유 NAT Gateway → IGW → 외부 API / 패키지 저장소.

EKS에 AWS Load Balancer Controller를 설치합니다. Kubernetes Ingress에 프론트엔드와 백엔드의 요청 경로를 정의하면, Controller가 해당 설정에 따라 ALB를 자동으로 생성하고 관리합니다.

<br>

### 외부 통신 및 라우팅(NAT)

이 구성에서 NAT Gateway는 **퍼블릭 IP가 없는 App Private Subnet의 EKS 노드가 외부에 먼저 연결할 수 있게 하는 출구**입니다. 내부에서 시작한 연결의 응답은 돌아올 수 있지만, 외부에서 NAT를 통해 노드로 새로운 연결을 시작할 수는 없습니다.

예를 들어 다음 작업에 사용합니다.

- ECR에서 프론트엔드·백엔드 컨테이너 이미지 다운로드
- Weather의 Open-Meteo 과거 날씨 API 호출
- Argo CD의 GitHub 저장소 조회
- Fluent Bit의 CloudWatch Logs 로그 전송
- 운영체제 패키지나 필요한 파일 다운로드

```text
App Private Subnet A의 노드 → NAT Gateway A → IGW → 외부 서비스
App Private Subnet B의 노드 → NAT Gateway A (AZ 간 통신) → IGW → 외부 서비스
```

Public NAT Gateway는 Public Subnet A에만 배치하고 Elastic IP를 연결합니다. 두 App Private Subnet의 라우트 테이블은 동일한 NAT Gateway A를 기본 경로로 사용합니다.

| 라우트 테이블 | 목적지 | 대상 |
| --- | --- | --- |
| Public Subnet A / B | 0.0.0.0/0 | IGW |
| App Private Subnet A | 0.0.0.0/0 | NAT Gateway A |
| App Private Subnet B | 0.0.0.0/0 | NAT Gateway A |
| DB Private Subnet A / B | VPC CIDR | local (인터넷 기본 경로 없음) |

VPC 내부 통신은 로컬 경로를 사용합니다. **ALB에서 Pod로 전달하는 요청, Backend의 RDS 접속, EFS 접근은 NAT Gateway를 거치지 않습니다.** NAT와 ALB를 서로 직렬로 연결하는 구성도 아닙니다.

<br>

### 학습용 설계 선택과 제약

| 선택 | 이유 | 제약 |
| --- | --- | --- |
| NAT Gateway 1개 공유 | NAT 개수에 따른 시간당 비용 절감 | AZ-A 장애 시 두 App 서브넷의 NAT 경유 외부 통신 영향, AZ-B에서 NAT에 접근할 때 AZ 간 전송 비용 발생 가능 |
| PostgreSQL RDS Single-AZ | Multi-AZ 구성 대비 학습 비용 절감 | Standby가 없으며 다른 AZ의 Standby로 자동 장애 전환 불가 |

NAT 처리 비용은 남으므로 전체 네트워크 비용이 절반으로 줄어드는 것은 아닙니다. NAT가 있는 AZ-A에 장애가 발생하면 AZ-B의 노드가 정상이어도 ECR 이미지 다운로드나 외부 API 호출이 실패할 수 있습니다. NAT 장애만으로 VPC 내부의 모든 통신이 중단되는 것은 아닙니다.

운영 환경으로 전환할 때는 외부 통신의 가용성을 위해 AZ별 NAT 배치를 검토하고, DB의 가용성 요구사항에 따라 RDS Multi-AZ 전환을 검토합니다.

#### 추가 비용 최적화 검토

- **ECR용 VPC Endpoint 사용:** ECR API, ECR DKR Interface Endpoint와 S3 Gateway Endpoint를 구성하면 일반적인 Private ECR 이미지 Pull에 NAT를 사용하지 않는 경로를 만들 수 있습니다. Interface Endpoint도 비용이 있으므로 사용량과 AZ 수에 따라 비교해야 합니다. 외부 API 등 인터넷 통신은 별도의 경로가 필요합니다.

<br>

### 참고 문서

- [AWS: NAT Gateway](https://docs.aws.amazon.com/vpc/latest/userguide/vpc-nat-gateway.html)
- [AWS: AZ별 NAT Gateway 구성](https://docs.aws.amazon.com/vpc/latest/userguide/nat-gateway-basics.html)
- [AWS: App Private Subnet과 NAT를 사용하는 VPC 예시](https://docs.aws.amazon.com/vpc/latest/userguide/vpc-example-private-subnets-nat.html)
- [AWS: Amazon ECR VPC Endpoint](https://docs.aws.amazon.com/AmazonECR/latest/userguide/vpc-endpoints.html)
- [AWS: RDS VPC 및 DB Subnet Group](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_VPC.Scenarios.html)
- [AWS: EKS 서브넷 및 로드 밸런서 구성](https://docs.aws.amazon.com/eks/latest/best-practices/subnets.html)
