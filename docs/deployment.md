## 인프라 구축

### Terraform 작성 순서

먼저 네트워크를 작성하고 확인한 뒤, 의존성이 없는 ECR, EKS, 그리고 EKS 보안 그룹을 참조하는 RDS·EFS 순서로 추가합니다. IAM 역할과 보안 그룹은 별도 단계로 나누지 않고, 해당 리소스를 사용하는 모듈 안에 함께 정의합니다. 아래는 구현·검증 단계이며, Terraform의 실제 리소스 생성 순서는 파일명이 아니라 리소스 간 참조와 의존성으로 결정됩니다.

| 단계 | 작성 대상 | 모듈 | 핵심 내용 및 확인 사항 |
| --- | --- | --- | --- |
| 1 | 기본 설정과 상태 관리 | 루트(`terraform/`) | AWS 인증·계정·리전 확인, Terraform 및 AWS Provider 버전 제약, 변수, 공통 태그, 상태 저장 방식 결정 |
| 2 | 네트워크 | `network` | VPC, 서브넷 6개, IGW, Elastic IP, NAT 1개, Public/App/DB 라우트 테이블과 연결, ALB 자동 탐색용 서브넷 태그 |
| 3 | ECR | `ecr` | frontend/flight-record-service/media-service 저장소 3개, 푸시 시 이미지 스캔, 수명 주기 정책 |
| 4 | EKS | `eks` | 클러스터·노드 IAM 역할, 클러스터 접근 설정, Managed Node Group 최소·희망 용량 2대, VPC CNI·CoreDNS·kube-proxy 등 기본 Add-on 구성 |
| 5 | RDS·EFS | `database`, `efs` | DB Subnet Group, RDS Single-AZ 1개, EFS와 App Subnet별 Mount Target 생성, 보안 그룹은 EKS 노드에서 오는 DB 포트·NFS(2049) 접근만 허용 |
| 6 | 클러스터 내부 구성 | `cluster-addons` + helm | LBC·EFS CSI Driver용 IAM 역할과 Pod Identity 연결, EFS CSI Driver Add-on은 Terraform으로, AWS Load Balancer Controller는 helm으로 설치 |
| 7 | 애플리케이션 배포 | - | 서비스별 DB·계정과 스키마 준비, 이미지 빌드 및 ECR Push, Deployment·Service·Ingress 및 Media 공유 PVC 배포 |

> RDS·EFS 보안 그룹은 허용할 출발지로 EKS 보안 그룹을 참조하므로 EKS 다음 단계에 작성합니다. 고객 관리형 KMS 키(`kms` 모듈)는 선택 사항이며, 기본적으로 AWS 관리형 키로 암호화합니다.

<br>

### 첫 구현 범위와 파일 구성

첫 단계에서는 **VPC 1개 + 서브넷 6개 + IGW 1개 + NAT 1개 + 라우팅**까지 구현합니다. 루트 모듈(`terraform/`)은 Provider·변수·공통 태그를 관리하고 하위 모듈을 조합하며, 리소스는 함께 생성·삭제되는 단위로 `modules/` 아래에 나눕니다. 이후 단계에서 필요한 모듈은 해당 단계에서 추가합니다.

```text
terraform/
├── versions.tf            # Terraform / Provider 버전 제약
├── providers.tf           # AWS Provider, 리전, 허용 계정, 공통 태그
├── variables.tf           # 프로젝트명, 리전, VPC CIDR, AZ, 서브넷 CIDR, ECR 저장소 이름, EKS 버전·접근 IP·노드 타입·노드 수·Add-on 버전, RDS 버전·인스턴스 클래스
├── locals.tf              # 공통 이름과 태그
├── main.tf                # 하위 모듈 호출
├── outputs.tf             # 계정·리전, VPC ID, 용도별 Subnet ID, ECR 저장소 URL, EKS 클러스터 이름·보안 그룹, RDS 엔드포인트·비밀번호 Secret ARN, EFS ID
├── terraform.example.tfvars
└── modules/
    ├── network/           # VPC, 서브넷 6개, IGW, EIP, NAT, 라우트 테이블
    │   ├── versions.tf
    │   ├── variables.tf
    │   ├── main.tf
    │   └── outputs.tf
    ├── ecr/               # 저장소 3개, 수명 주기 정책
    │   ├── versions.tf
    │   ├── variables.tf
    │   ├── main.tf
    │   └── outputs.tf
    ├── eks/               # 클러스터, Access Entry, Managed Node Group, Add-on
    │   ├── versions.tf
    │   ├── variables.tf
    │   ├── iam.tf         # 클러스터·노드 IAM Role
    │   ├── main.tf
    │   └── outputs.tf
    ├── database/          # DB Subnet Group, RDS 보안 그룹, PostgreSQL (비밀번호는 Secrets Manager)
    │   ├── versions.tf
    │   ├── variables.tf
    │   ├── main.tf
    │   └── outputs.tf
    ├── efs/               # 파일 시스템, App Subnet별 Mount Target, NFS 보안 그룹
    │   ├── versions.tf
    │   ├── variables.tf
    │   ├── main.tf
    │   └── outputs.tf
    └── cluster-addons/    # 클러스터 내부 컴포넌트용 AWS 권한과 Add-on
        ├── versions.tf
        ├── variables.tf
        ├── iam.tf         # LBC·EFS CSI 공통 Pod Identity 신뢰 정책
        ├── lbc.tf         # LBC IAM 정책·역할, Pod Identity 연결
        ├── efs_csi.tf     # EFS CSI IAM 역할, Add-on(Pod Identity 연결 포함)
        ├── outputs.tf
        └── policies/
            └── aws-load-balancer-controller-v3.7.1.json  # LBC 공식 IAM 정책 (버전 고정)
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

### AWS Load Balancer Controller 설치 (6단계)

`cluster-addons` 모듈을 apply해 IAM 역할과 Pod Identity 연결(`kube-system/aws-load-balancer-controller`)을 먼저 만든 뒤, 컨트롤러 자체는 helm으로 설치합니다. 컨트롤러는 Pod Identity로 AWS 권한을 받으므로 ServiceAccount에 역할 annotation을 달지 않습니다.

먼저 kubeconfig를 설정하고 설치 대상 클러스터를 확인합니다.

```powershell
$clusterName = terraform -chdir=terraform output -raw eks_cluster_name
$awsRegion = terraform -chdir=terraform output -raw region

aws eks update-kubeconfig --region $awsRegion --name $clusterName
kubectl config current-context
kubectl get nodes
```

현재 context가 대상 EKS 클러스터를 가리키고 노드가 `Ready`인지 확인한 뒤, 같은 PowerShell 세션에서 Helm 설치를 진행합니다. 

```powershell
winget install Helm.Helm
helm repo add eks https://aws.github.io/eks-charts
helm repo update eks

$vpcId = terraform -chdir=terraform output -raw vpc_id
helm install aws-load-balancer-controller eks/aws-load-balancer-controller `
  -n kube-system `
  --version 3.7.1 `
  --set clusterName=$clusterName `
  --set serviceAccount.create=true `
  --set serviceAccount.name=aws-load-balancer-controller `
  --set region=$awsRegion `
  --set vpcId=$vpcId
```

설치 후 `kubectl get deployment -n kube-system aws-load-balancer-controller`에서 READY가 `2/2`인지 확인합니다. Chart 3.7.1은 컨트롤러 v3.7.1이며, 버전을 올릴 때는 `policies/`의 IAM 정책 파일도 같은 태그로 교체합니다.

> 클러스터를 삭제할 때는 먼저 Ingress/Service로 생성된 ALB·NLB를 지우고(`kubectl delete ingress,svc ...`), 컨트롤러를 제거한 뒤 `terraform destroy`를 실행합니다. 컨트롤러가 만든 로드밸런서는 Terraform 상태에 없어서 VPC 삭제가 실패할 수 있습니다.

<br>

### Terraform 상태 관리

- 상태 파일과 비밀 값이 포함된 변수 파일은 Git에 커밋하지 않습니다.
- `.terraform.lock.hcl`은 Git에 커밋해 다른 환경에서도 동일한 Provider 버전을 사용하도록 관리합니다.
- 팀 협업이나 CI/CD 환경에서는 S3 같은 원격 백엔드로 Terraform 상태를 관리하는 것이 권장됩니다. 이 프로젝트는 개인 학습용이므로 상태 파일을 로컬에서 관리하며, Git에는 커밋하지 않습니다.


<br>

### 참고 문서

- [HashiCorp: Terraform S3 Backend](https://developer.hashicorp.com/terraform/language/backend/s3)
- [HashiCorp: Terraform Dependency Lock File](https://developer.hashicorp.com/terraform/language/files/dependency-lock)
- [AWS: Install AWS Load Balancer Controller with Helm](https://docs.aws.amazon.com/eks/latest/userguide/lbc-helm.html)
- [AWS: Use Amazon EFS CSI driver](https://docs.aws.amazon.com/eks/latest/userguide/efs-csi.html)
- [AWS: EKS Pod Identity](https://docs.aws.amazon.com/eks/latest/userguide/pod-identities.html)
