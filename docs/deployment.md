## 인프라 구축

### Terraform 작성 순서

먼저 네트워크를 작성하고 확인한 뒤, 이를 사용하는 데이터 서비스와 EKS를 추가합니다. 아래는 구현·검증 단계이며, Terraform의 실제 리소스 생성 순서는 파일명이 아니라 리소스 간 참조와 의존성으로 결정됩니다.

| 단계 | 작성 대상 | 핵심 내용 및 확인 사항 |
| --- | --- | --- |
| 1 | 기본 설정과 상태 관리 | AWS 인증·계정·리전 확인, Terraform 및 AWS Provider 버전 제약, 변수, 공통 태그, 상태 저장 방식 결정 |
| 2 | 네트워크 | VPC, 서브넷 6개, IGW, Elastic IP, NAT 1개, Public/App/DB 라우트 테이블과 연결 구성 |
| 3 | IAM과 보안 그룹 | EKS 클러스터·노드 역할, RDS DB 포트 접근, EFS NFS 접근 범위 정의 |
| 4 | ECR·RDS·EFS | frontend/flight-record-service/media-service 저장소 3개, DB Subnet Group, RDS Single-AZ 1개, EFS와 App Subnet별 Mount Target 생성 |
| 5 | EKS | 클러스터 접근 설정, Managed Node Group 최소·희망 용량 2대, VPC CNI·CoreDNS·kube-proxy 등 기본 Add-on 구성 |
| 6 | 클러스터 내부 구성 | AWS Load Balancer Controller, EFS CSI Driver와 각각의 AWS 접근 권한 구성 |
| 7 | 애플리케이션 배포 | 서비스별 DB·계정과 스키마 준비, 이미지 빌드 및 ECR Push, Deployment·Service·Ingress 및 Media 공유 PVC 배포 |

<br>

### 첫 구현 범위와 파일 구성

첫 단계에서는 **VPC 1개 + 서브넷 6개 + IGW 1개 + NAT 1개 + 라우팅**까지 구현합니다. 루트 모듈(`terraform/`)은 Provider·변수·공통 태그를 관리하고 하위 모듈을 조합하며, 리소스는 함께 생성·삭제되는 단위로 `modules/` 아래에 나눕니다. 이후 단계의 모듈(kms, database, efs, ecr, eks 등)은 해당 단계에서 추가합니다.

```text
terraform/
├── versions.tf            # Terraform / Provider 버전 제약
├── providers.tf           # AWS Provider, 리전, 허용 계정, 공통 태그
├── variables.tf           # 프로젝트명, 리전, VPC CIDR, AZ, 서브넷 CIDR
├── locals.tf              # 공통 이름과 태그
├── main.tf                # 하위 모듈 호출
├── outputs.tf             # 계정·리전, VPC ID, 용도별 Subnet ID
├── terraform.example.tfvars
└── modules/
    └── network/           # VPC, 서브넷 6개, IGW, EIP, NAT, 라우트 테이블
        ├── versions.tf
        ├── variables.tf
        ├── main.tf
        └── outputs.tf
```

<br>

### 검증 및 적용 순서

Terraform 파일을 작성한 후 `terraform/` 디렉터리에서 아래 순서로 진행합니다.

1. `terraform fmt -check`: 코드 포맷 확인
2. `terraform init`: Provider 설치와 백엔드 초기화
3. `terraform validate`: 설정 구문과 내부 일관성 검증
4. `terraform plan`: 생성·변경·삭제 예정 리소스 확인
5. `terraform apply`: 변경 계획 확인 후 적용

Plan에서는 리소스 수와 라우팅 대상을 확인합니다. 특히 두 App 서브넷이 NAT Gateway A를 사용하고, DB 서브넷에는 NAT/IGW 기본 경로가 생기지 않는지 확인합니다.

<br>

### Terraform 상태 관리

- 상태 파일과 비밀 값이 포함된 변수 파일은 Git에 커밋하지 않습니다.
- `.terraform.lock.hcl`은 Git에 커밋해 다른 환경에서도 동일한 Provider 버전을 사용하도록 관리합니다.
- 팀 협업이나 CI/CD 환경에서는 S3 같은 원격 백엔드로 Terraform 상태를 관리하는 것이 권장됩니다. 이 프로젝트는 개인 학습용이므로 상태 파일을 로컬에서 관리하며, Git에는 커밋하지 않습니다.


<br>

### 참고 문서

- [HashiCorp: Terraform S3 Backend](https://developer.hashicorp.com/terraform/language/backend/s3)
- [HashiCorp: Terraform Dependency Lock File](https://developer.hashicorp.com/terraform/language/files/dependency-lock)
