## Terraform으로 구축하는 AWS EKS MSA

Terraform으로 VPC부터 EKS 클러스터까지 구축하고, 그 위에 MSA 애플리케이션을 GitOps로 배포한다. 배포 대상은 항공 여행 기록 서비스(Vue 화면 1개, Spring Boot 서비스 3개)다.

- **Terraform:** 모듈 7개로 네트워크, EKS, RDS, EFS, ECR, IAM 구성
- **EKS:** 2개 AZ의 Managed Node Group, Pod Identity, ALB Ingress, EFS 공유 볼륨
- **배포 자동화:** GitHub Actions가 이미지를 빌드하고 Argo CD가 클러스터에 반영

<br>

### 인프라 구성도

![두 AZ의 서브넷 6개와 공유 NAT, ALB, EKS 앱 4개, RDS Single-AZ, EFS, ECR, Open-Meteo 연동, GitHub Actions·Argo CD 배포 흐름과 노드별 Fluent Bit의 CloudWatch Logs 전송 경로](docs/images/aws-eks-architecture.png)

<br>

### Terraform 구성

| 모듈 | 만드는 리소스 |
| --- | --- |
| `network` | VPC, 서브넷 6개(Public·App·DB × 2 AZ), IGW, NAT Gateway 1개, 라우트 테이블 |
| `ecr` | 이미지 저장소 4개, 수명 주기 정책 |
| `eks` | 클러스터, Managed Node Group, Access Entry, 기본 Add-on(metrics-server 포함), control plane 로그 |
| `database` | RDS PostgreSQL(Single-AZ), DB 보안 그룹 |
| `efs` | 공유 파일 시스템, AZ별 Mount Target |
| `cluster-addons` | EFS CSI Driver, Load Balancer Controller·Fluent Bit용 IAM 역할과 Pod Identity 연결, 컨테이너 로그 그룹 |
| `github-actions` | GitHub OIDC로 사용하는 ECR Push 전용 IAM 역할 |

Terraform은 AWS 리소스까지 관리한다. 클러스터 안의 구성 요소는 다음과 같이 나눠 관리한다.

| 관리 도구 | 대상 |
| --- | --- |
| Terraform | AWS 리소스, EKS Add-on |
| Helm | AWS Load Balancer Controller, Argo CD, Fluent Bit |
| Argo CD | 애플리케이션 ConfigMap·Deployment·Service·Ingress (`k8s/kustomization.yaml`) |
| kubectl | Namespace, StorageClass, PVC, DB 초기화 Job |

<br>

### EKS 구성과 설계 이유

| 항목 | 구성 | 이유 |
| --- | --- | --- |
| 노드 | Private 서브넷의 `t3.medium` 2대 (최대 3대) | 노드를 인터넷에 직접 노출하지 않음 |
| AWS 권한 | Pod Identity | 노드 역할이 아니라 필요한 Pod에만 권한 부여 |
| 클러스터 접근 | Access Entry, API 공개 엔드포인트의 접근 IP 제한 | 관리자와 접근 범위를 코드로 명시 |
| 외부 요청 | Ingress 1개 → ALB 1개, 경로별로 Pod IP에 직접 전달 | 서비스마다 로드밸런서를 만들지 않음 |
| 사진 저장 | EFS (ReadWriteMany) | 여러 노드의 `media-service` Pod가 같은 파일 사용 |
| DB | RDS 1대 안에서 서비스별 DB·계정 분리 | 비용을 줄이면서 데이터 경계 유지 |
| 메트릭·로그 | metrics-server, Fluent Bit → CloudWatch Logs (7일 보존) | `kubectl top`으로 사용량 확인, Pod가 교체돼도 앱 로그 유지 |
| 비용 | NAT Gateway 1개, RDS Single-AZ | 비용 절감. 대신 AZ 장애에 취약 |

자세한 내용은 [아키텍처 문서](docs/architecture.md)를 참고한다.

<br>

### 배포 흐름

`main`의 `frontend/` 또는 `services/`가 바뀌면 이미지를 빌드하고, 클러스터 안의 Argo CD가 새 이미지 태그를 감지해 배포한다.

```mermaid
flowchart LR
    PUSH["📝 main에 소스 Push"]
    BUILD["⚙️ GitHub Actions<br/>이미지 4개 빌드"]
    ECR["📦 ECR Push"]
    TAG["📋 kustomization.yaml<br/>이미지 태그 갱신·커밋"]
    ARGO["🔄 Argo CD<br/>main의 k8s/ 변경 감지·동기화"]
    EKS["☁️ EKS<br/>Pod 롤링 업데이트"]

    PUSH --> BUILD --> ECR --> TAG --> ARGO --> EKS
```

GitHub Actions는 **이미지 빌드와 태그 갱신까지만** 수행한다. 배포는 Argo CD가 Git을 읽어 처리하므로 Actions에 클러스터 접근 권한이 필요하지 않다.

실행 명령과 확인 절차는 [이미지 빌드 자동화와 배포](docs/deployment.md#이미지-빌드-자동화와-배포-8단계)를 참고한다.

<br>

### 구축 순서

**준비물:** AWS 계정과 AWS CLI 로그인, Terraform 1.16 이상, kubectl, Helm, 계정에 등록된 GitHub OIDC Provider

`terraform.tfvars`에 계정 ID와 내 공인 IP를 입력한 뒤 적용한다.

```powershell
Copy-Item terraform/terraform.example.tfvars terraform/terraform.tfvars
```

```powershell
terraform -chdir=terraform init
terraform -chdir=terraform plan
terraform -chdir=terraform apply
```

그다음 아래 순서로 진행한다. 명령은 [구축·배포 문서](docs/deployment.md)에 있다.

1. AWS Load Balancer Controller와 Fluent Bit 설치 (Helm)
2. Namespace, EFS PVC, 서비스별 DB와 Secret 준비 (`k8s/storage/efs-storageclass.yaml`의 `fileSystemId`를 새 EFS ID로 변경)
3. 이미지 빌드와 ECR Push
4. Argo CD 설치와 Application 등록 → 애플리케이션 자동 배포

> 다른 계정에서 사용하려면 다음 값도 바꿔야 한다.
> - 계정 ID: `k8s/`의 이미지 주소, `.github/workflows/deploy.yml`
> - GitHub 저장소: Terraform 변수 `github_oidc_subject`, `argocd/application.yaml`
> - 접속을 허용할 IP: `k8s/ingress.yaml`

<br>

### 리소스 삭제

EKS, NAT Gateway, RDS, ALB는 켜 둔 시간만큼 비용이 발생한다. ALB는 Terraform이 아니라 Ingress를 통해 만들어지므로 **먼저 지워야** `terraform destroy`가 VPC 삭제에서 막히지 않는다.

```powershell
kubectl -n argocd delete application flight-record      # 자동 복구 중지
kubectl delete -k k8s                                   # 앱과 Ingress(ALB) 삭제
kubectl -n flight-record delete pvc media-efs
```

ALB 목록에 `flight-record-prod-alb`가 없는지 확인한 뒤 나머지를 삭제한다.

```powershell
aws elbv2 describe-load-balancers --region us-west-2 --query "LoadBalancers[].LoadBalancerName"
```

```powershell
terraform -chdir=terraform destroy
```

DB 데이터, 사진, ECR 이미지도 함께 삭제되며 RDS 최종 스냅샷은 남지 않는다.

<br>

### 배포되는 애플리케이션

![탑승 정보·후기·사진과 도착지 날씨, 기록별 삭제 버튼이 보이는 목록](frontend/docs/screenshots/flight-record-list.jpg)

닉네임으로 시작해 탑승 기록과 사진을 남기고, 도착지의 과거 날씨를 함께 보는 서비스다.

| 배포 단위 | 역할 | 저장소 |
| --- | --- | --- |
| `frontend` | Vue 3 + Quasar 화면 (Nginx) | - |
| `flight-record-service` | 게스트, 탑승 기록 | RDS |
| `media-service` | 사진 업로드, 썸네일 | RDS, EFS |
| `weather-service` | Open-Meteo 과거 날씨 조회 | Pod 메모리 캐시 |

로컬 실행은 [백엔드](services/README.md#로컬-실행)와 [프론트엔드](frontend/README.md#실행-방법) 문서를 참고한다.

<br>

### 프로젝트 구조

```text
.
├── terraform/           # AWS 인프라 (루트 모듈 + modules/ 7개)
├── k8s/                 # Deployment, Service, Ingress, PVC 등
├── argocd/              # Argo CD Helm values, Application
├── observability/       # Fluent Bit Helm values (컨테이너 로그 → CloudWatch)
├── .github/workflows/   # 이미지 빌드·ECR Push·태그 갱신
├── services/            # Spring Boot 서비스 3개
├── frontend/            # Vue 3 + Quasar
└── docs/                # 아키텍처, 구축·배포, API 문서
```

<br>

### 상세 문서

| 궁금한 내용 | 문서 |
| --- | --- |
| AWS 네트워크 구성과 설계 이유 | [docs/architecture.md](docs/architecture.md) |
| 인프라 구축부터 배포까지 명령 | [docs/deployment.md](docs/deployment.md) |
| Kubernetes 리소스 관계 | [k8s/README.md](k8s/README.md) |
| 서비스 역할, ERD, 로컬 실행 | [services/README.md](services/README.md) |
| 화면과 사용 방법 | [frontend/README.md](frontend/README.md) |
| API 목록과 예정 기능 | [docs/api.md](docs/api.md) |

<br>

### 커밋 컨벤션

[Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/)를 기반으로 `type(scope): 한국어 설명` 형식을 사용한다.

- **type:** `feat` 기능 추가, `fix` 오류 수정, `refactor` 구조 개선, `docs` 문서, `test` 테스트, `build` 의존성·빌드 설정, `ci` 자동화, `chore` 기타 관리
- **scope:** `frontend`, `flight-record`, `media`, `weather`, `terraform`, `k8s`, `repo` (저장소 공통)

```text
feat(flight-record): 탑승 기록 등록 API 구현
fix(media): 사진 삭제 시 소유권 검증 누락 수정
docs: 로컬 실행 방법 추가
ci(frontend): 이미지 빌드 워크플로 추가
```
