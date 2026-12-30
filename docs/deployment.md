## 인프라 구축

### Terraform 작성 순서

먼저 네트워크를 작성하고 확인한 뒤, 의존성이 없는 ECR, EKS, 그리고 EKS 보안 그룹을 참조하는 RDS·EFS 순서로 추가합니다. IAM 역할과 보안 그룹은 별도 단계로 나누지 않고, 해당 리소스를 사용하는 모듈 안에 함께 정의합니다. 아래는 구현·검증 단계이며, Terraform의 실제 리소스 생성 순서는 파일명이 아니라 리소스 간 참조와 의존성으로 결정됩니다.

| 단계 | 작성 대상 | 모듈 | 핵심 내용 및 확인 사항 |
| --- | --- | --- | --- |
| 1 | 기본 설정과 상태 관리 | 루트(`terraform/`) | AWS 인증·계정·리전 확인, Terraform 및 AWS Provider 버전 제약, 변수, 공통 태그, 상태 저장 방식 결정 |
| 2 | 네트워크 | `network` | VPC, 서브넷 6개, IGW, Elastic IP, NAT 1개, Public/App/DB 라우트 테이블과 연결, ALB 자동 탐색용 서브넷 태그 |
| 3 | ECR | `ecr` | frontend/flight-record-service/media-service/weather-service 저장소 4개, 푸시 시 이미지 스캔, 수명 주기 정책 |
| 4 | EKS | `eks` | 클러스터·노드 IAM 역할, 클러스터 접근 설정, Managed Node Group 최소·희망 용량 2대, VPC CNI·CoreDNS·kube-proxy·metrics-server 등 기본 Add-on 구성 |
| 5 | RDS·EFS | `database`, `efs` | DB Subnet Group, RDS Single-AZ 1개, EFS와 App Subnet별 Mount Target 생성, 보안 그룹은 EKS 노드에서 오는 DB 포트·NFS(2049) 접근만 허용 |
| 6 | 클러스터 내부 구성 | `cluster-addons` + helm | LBC·EFS CSI Driver·Fluent Bit용 IAM 역할과 Pod Identity 연결, 컨테이너 로그 그룹, EFS CSI Driver Add-on은 Terraform으로, AWS Load Balancer Controller와 Fluent Bit은 helm으로 설치 |
| 7 | 애플리케이션 배포 | - | 서비스별 DB·계정과 스키마 준비, 이미지 빌드 및 ECR Push, Deployment·Service·Ingress 및 Media 공유 PVC 배포 |
| 8 | 빌드·배포 자동화 | `github-actions` + workflow + Argo CD | GitHub OIDC CI 역할(ECR Push), 이미지 빌드·Push와 `newTag` 커밋, Argo CD가 main의 k8s 리소스를 자동 반영 |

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
    ├── ecr/               # 저장소 4개, 수명 주기 정책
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
    ├── cluster-addons/    # 클러스터 내부 컴포넌트용 AWS 권한과 Add-on
    │   ├── versions.tf
    │   ├── variables.tf
    │   ├── iam.tf         # LBC·EFS CSI·Fluent Bit 공통 Pod Identity 신뢰 정책
    │   ├── lbc.tf         # LBC IAM 정책·역할, Pod Identity 연결
    │   ├── efs_csi.tf     # EFS CSI IAM 역할, Add-on(Pod Identity 연결 포함)
    │   ├── fluent_bit.tf  # 컨테이너 로그 그룹, Fluent Bit IAM 역할, Pod Identity 연결
    │   ├── outputs.tf
    │   └── policies/
    │       └── aws-load-balancer-controller-v3.7.1.json  # LBC 공식 IAM 정책 (버전 고정)
    └── github-actions/    # GitHub OIDC CI 역할 (ECR Push)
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

<br>

### AWS Load Balancer Controller 설치 (6단계)

`cluster-addons` 모듈을 apply해 IAM 역할과 Pod Identity 연결(`kube-system/aws-load-balancer-controller`)을 먼저 만든 뒤, 컨트롤러 자체는 helm으로 설치합니다. 컨트롤러는 Pod Identity로 AWS 권한을 받으므로 ServiceAccount에 역할 annotation을 달지 않습니다.

- 먼저 kubeconfig를 설정하고 설치 대상 클러스터를 확인합니다.

```powershell
$clusterName = terraform -chdir=terraform output -raw eks_cluster_name
$awsRegion = terraform -chdir=terraform output -raw region

aws eks update-kubeconfig --region $awsRegion --name $clusterName
kubectl config current-context
kubectl get nodes
```

- 현재 context가 대상 EKS 클러스터를 가리키고 노드가 `Ready`인지 확인한 뒤, 같은 PowerShell 세션에서 Helm 설치를 진행합니다.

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

<br>

### 컨테이너 로그 수집: Fluent Bit 설치 (6단계)

Fluent Bit은 노드마다 Pod 하나씩(DaemonSet) 실행되며, `flight-record` Namespace의 컨테이너 로그를 CloudWatch Logs로 보냅니다. 로그 그룹(7일 보존)과 IAM 역할, Pod Identity 연결은 `cluster-addons` 모듈이 만들므로 먼저 apply합니다.

설치 후에 새로 쌓이는 로그만 전송하므로 애플리케이션보다 먼저 설치합니다. 프로젝트 루트에서 실행합니다.

```powershell
helm repo add eks https://aws.github.io/eks-charts
helm repo update eks
helm upgrade --install aws-for-fluent-bit eks/aws-for-fluent-bit `
  -n kube-system `
  --version 0.2.1 `
  --values observability/aws-for-fluent-bit-values.yaml
kubectl rollout status daemonset/aws-for-fluent-bit -n kube-system
```

`observability/aws-for-fluent-bit-values.yaml`에는 리전과 로그 그룹 이름이 직접 적혀 있습니다. 리전이나 클러스터 이름을 바꾸면 함께 수정합니다.

#### 로그 확인

애플리케이션을 배포한 뒤 최근 로그가 들어오는지 확인합니다.

```powershell
aws logs tail /aws/eks/flight-record-prod-eks/containers --region us-west-2 --since 10m
```

특정 서비스의 로그만 보려면 CloudWatch 콘솔의 Logs Insights에서 이 로그 그룹을 선택하고 조회합니다.

```text
fields @timestamp, kubernetes.pod_name, log
| filter kubernetes.container_name = "media-service"
| sort @timestamp desc
| limit 50
```

로그가 없으면 Fluent Bit 자체 로그에서 권한 오류(`AccessDenied`)가 있는지 확인합니다.

```powershell
kubectl logs -n kube-system -l app.kubernetes.io/name=aws-for-fluent-bit --tail=50
```

> API 요청은 ALB에서 백엔드로 바로 전달되고 백엔드는 요청마다 로그를 남기지 않으므로, 누가 어떤 API를 호출했는지는 이 로그로 확인할 수 없습니다.

<br>

### 네임스페이스와 Media 공유 스토리지 준비 (7단계 ①)

Media 서비스의 사진은 EFS에 저장합니다. StorageClass `efs-sc`(`k8s/storage/`)는 EFS CSI 동적 프로비저닝으로 PVC마다 EFS Access Point를 만들고, Access Point가 파일 소유자를 uid/gid `1000`으로 강제합니다. PVC `media-efs`(`k8s/media-service/pvc.yaml`)는 media-service 복제본이 함께 쓰도록 `ReadWriteMany`로 만들며, Pod의 `/media/images`(`MEDIA_STORAGE_ROOT`)에 마운트합니다. 전송 중 암호화(TLS)는 드라이버 기본값으로 적용됩니다.

```powershell
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/storage/efs-storageclass.yaml
kubectl apply -f k8s/media-service/pvc.yaml
kubectl get pvc -n flight-record media-efs
```

PVC가 `Bound`이면 완료입니다. StorageClass의 `fileSystemId`는 `terraform output efs_file_system_id` 값이므로 EFS를 다시 만들면 함께 변경합니다.

> `media-efs` PVC를 삭제하면 Access Point도 삭제됩니다(`reclaimPolicy: Delete`). 파일은 EFS에 남지만 PVC를 다시 만들면 새 디렉터리를 사용하므로, 애플리케이션을 재배포할 때 PVC는 삭제하지 않습니다.

<br>

### 서비스 DB 준비 (7단계 ②)

이 단계는 Flight Record와 Media에만 해당합니다. Weather는 DB·계정·DB Secret을 추가하지 않습니다.

RDS는 DB Subnet에만 있어 PC에서 직접 접속할 수 없으므로, 클러스터 안에서 일회성 Job(`k8s/db-init/`)으로 서비스별 계정과 DB를 만듭니다. 각 서비스 계정이 자기 DB의 소유자가 되어 Flyway가 테이블을 만들 수 있고, 다른 서비스 DB에는 접속할 수 없습니다. 서비스 비밀번호는 무작위로 생성해 Kubernetes Secret에만 저장하며(파일·Git에 남기지 않음), 애플리케이션은 이 Secret을 `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` 환경 변수로 읽습니다.

프로젝트 루트에서 실행합니다.

```powershell
# 1) 네임스페이스와 서비스 DB Secret (애플리케이션 배포 때도 사용)
kubectl apply -f k8s/namespace.yaml
$dbHost = terraform -chdir=terraform output -raw db_endpoint
function New-DbPassword { $b = New-Object byte[] 24; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b) -replace '[+/=]','' }

kubectl create secret generic flight-record-service-db -n flight-record `
  --from-literal=DB_URL="jdbc:postgresql://${dbHost}:5432/flight_record_db?sslmode=require" `
  --from-literal=DB_USERNAME=flight_record_app `
  --from-literal=DB_PASSWORD=$(New-DbPassword)

kubectl create secret generic media-service-db -n flight-record `
  --from-literal=DB_URL="jdbc:postgresql://${dbHost}:5432/media_db?sslmode=require" `
  --from-literal=DB_USERNAME=media_app `
  --from-literal=DB_PASSWORD=$(New-DbPassword)

# 2) 마스터 계정 임시 Secret (Secrets Manager에서 조회)
$secretArn = terraform -chdir=terraform output -raw db_master_user_secret_arn
$master = aws secretsmanager get-secret-value --secret-id $secretArn --query SecretString --output text | ConvertFrom-Json
kubectl create secret generic rds-master -n flight-record `
  --from-literal=host=$dbHost --from-literal=username=$($master.username) --from-literal=password=$($master.password)

# 3) SQL을 ConfigMap으로 올리고 Job 실행
kubectl create configmap db-init-sql -n flight-record --from-file=k8s/db-init/init-databases.sql
kubectl apply -f k8s/db-init/db-init-job.yaml
kubectl logs -n flight-record job/db-init -f
```

로그가 오류 없이 `CREATE ROLE`, `ALTER ROLE`, `GRANT ROLE`, `CREATE DATABASE`, `REVOKE`로 끝나면 완료입니다. 확인 후 마스터 Secret과 Job을 정리하고, 서비스 DB Secret 2개는 애플리케이션 배포에 쓰므로 남겨 둡니다.

```powershell
kubectl delete job db-init -n flight-record
kubectl delete configmap db-init-sql -n flight-record
kubectl delete secret rds-master -n flight-record
```

SQL은 다시 실행해도 안전하며, 실행할 때마다 서비스 계정 비밀번호를 Secret 값으로 맞춥니다. 클러스터를 다시 만들었다면 위 절차를 처음부터 다시 실행합니다.

> 학습용 설정: `sslmode=require`는 연결을 암호화하지만 RDS 서버 인증서는 검증하지 않습니다. 검증하려면 `verify-full`과 RDS CA 번들이 필요합니다.

<br>

### 이미지 빌드 및 ECR Push (7단계 ③)

각 Dockerfile은 빌드 단계와 실행 단계를 나눈 멀티 스테이지 구성입니다.

| 이미지 | 빌드 | 실행 |
| --- | --- | --- |
| `frontend` | `node:24-alpine`에서 `npm ci` → `quasar build` | `nginxinc/nginx-unprivileged:stable-alpine`이 `dist/spa`를 8080 포트로 서빙 |
| `flight-record-service`, `media-service`, `weather-service` | `eclipse-temurin:17-jdk-noble`에서 `bootJar` (테스트 제외) | `eclipse-temurin:17-jre-noble`, uid 1000, prod 프로필 8080 포트 |

- 노드가 x86_64(AL2023_x86_64)이므로 `--platform linux/amd64`로 빌드합니다.
- 이미지는 환경에 독립적으로 만들고, `SPRING_PROFILES_ACTIVE`는 공통 ConfigMap에서, Flight Record·Media의 DB 접속 정보는 서비스별 Secret에서 전달합니다.
- 백엔드 컨테이너 uid 1000은 EFS StorageClass의 Access Point uid/gid와 같습니다.
- JVM 힙은 컨테이너 메모리 제한의 75%(`-XX:MaxRAMPercentage=75.0`)를 사용하므로 Deployment에서 메모리 제한을 지정합니다.

Docker Desktop을 실행한 뒤 프로젝트 루트에서 진행합니다. 이미지 태그로 사용할 Git 커밋에 Dockerfile·의존성 파일·애플리케이션 소스 변경을 먼저 포함합니다. 커밋하지 않은 파일도 Docker 빌드에 포함될 수 있으므로 `git status --short`로 빌드 대상 변경이 남아 있지 않은지 확인합니다.

PowerShell 파이프에서 ECR 로그인 시 `400 Bad Request`가 발생했던 환경이므로, 아래처럼 CMD 내부 파이프로 인증 토큰을 전달합니다. `Login Succeeded`를 확인한 뒤 빌드하고, 각 빌드가 성공한 뒤 해당 이미지를 Push합니다.

```powershell
$registry = "452841897831.dkr.ecr.us-west-2.amazonaws.com"
cmd /d /c "aws ecr get-login-password --region us-west-2 | docker login --username AWS --password-stdin $registry"
$tag = git rev-parse --short HEAD

docker build --platform linux/amd64 -t "$registry/flight-record-prod/frontend:$tag" frontend
docker build --platform linux/amd64 -t "$registry/flight-record-prod/flight-record-service:$tag" services/flight-record-service
docker build --platform linux/amd64 -t "$registry/flight-record-prod/media-service:$tag" services/media-service
docker build --platform linux/amd64 -t "$registry/flight-record-prod/weather-service:$tag" services/weather-service

docker push "$registry/flight-record-prod/frontend:$tag"
docker push "$registry/flight-record-prod/flight-record-service:$tag"
docker push "$registry/flight-record-prod/media-service:$tag"
docker push "$registry/flight-record-prod/weather-service:$tag"
```

ECR 저장소는 태그 변경 불가(IMMUTABLE)이므로 기존 태그가 가리키는 이미지를 다른 이미지로 덮어쓸 수 없습니다. 코드를 수정한 뒤에는 커밋해 새 해시로 태그를 만듭니다. Push 결과는 `aws ecr describe-images --repository-name flight-record-prod/frontend --region us-west-2`로 확인하며, 나머지 세 저장소도 같은 방식으로 확인합니다.

<br>

### 애플리케이션 배포 (7단계 ④)

`k8s/kustomization.yaml`이 애플리케이션 리소스(공통 ConfigMap, 서비스별 Deployment·Service, Ingress)를 묶고, 배포할 이미지 태그를 한 곳에서 지정합니다. 네임스페이스·StorageClass·PVC는 포함하지 않아 `kubectl delete -k k8s`로 앱을 내려도 사진 저장소는 유지됩니다. 현재 `apply -k`는 Ingress도 함께 적용하므로, ⑤단계의 Ingress 설정까지 확인한 뒤 실행합니다.

| 리소스 | 내용 |
| --- | --- |
| `backend-config` ConfigMap | `SPRING_PROFILES_ACTIVE=prod`, liveness/readiness 헬스 그룹 활성화 |
| `flight-record-service`, `media-service` | 복제본 2개, uid 1000, 요청 CPU 250m·메모리 512Mi, 메모리 제한 768Mi, DB 접속 정보는 7단계 ②의 Secret을 `envFrom`으로 전달 |
| `media-service` 추가 설정 | `media-efs` PVC를 `/media/images`에 마운트해 복제본이 함께 사용 |
| `weather-service` | 복제본 2개, uid 1000, 요청 CPU 250m·메모리 384Mi, 메모리 제한 512Mi. 공통 ConfigMap만 사용하며 DB Secret·PVC 없음 |
| `frontend` | 복제본 2개, uid 101(nginx-unprivileged) |
| Service | 모두 ClusterIP, 80 → 컨테이너 8080 |

현재 복제본은 서비스별 2개지만 서로 다른 노드에 배치하는 규칙은 없습니다. 노드 장애에도 서비스를 유지하려면 `topologySpreadConstraints` 등의 분산 배치 설정을 추가합니다.

백엔드 프로브는 Spring Boot 헬스 그룹을 사용합니다. liveness는 DB 같은 외부 시스템에 의존하지 않고(`/actuator/health/liveness`), readiness는 요청을 받을 준비 상태(`/actuator/health/readiness`)를 확인합니다. Flight Record·Media의 startupProbe는 Flyway 마이그레이션을 포함해 최대 3분, DB를 사용하지 않는 Weather는 최대 2분까지 기다립니다. 

아래는 Argo CD 도입 전 최초 수동 배포 절차입니다. `k8s/kustomization.yaml`의 `newTag` 4개를 ECR에 Push한 이미지 태그로 맞춥니다. 8단계에서 Argo CD를 등록한 뒤에는 Git 변경·push로 배포하며, 로컬 `apply -k`는 반복하지 않습니다. 각 명령의 성공을 확인하며 진행하고, 롤아웃이 실패하면 Pod 상태·이벤트·로그를 확인한 뒤 다음 검증으로 넘어갑니다.

```powershell
kubectl apply -k k8s
kubectl rollout status deployment/frontend -n flight-record --timeout=180s
kubectl rollout status deployment/flight-record-service -n flight-record --timeout=300s
kubectl rollout status deployment/media-service -n flight-record --timeout=300s
kubectl rollout status deployment/weather-service -n flight-record --timeout=300s
kubectl get pods -n flight-record -o wide

# Flyway 마이그레이션 (7단계 ② DB·계정 확인)
kubectl logs -n flight-record deploy/flight-record-service | Select-String 'Flyway|Migrat|Schema'
kubectl logs -n flight-record deploy/media-service | Select-String 'Flyway|Migrat|Schema'

# EFS 마운트 확인
kubectl exec -n flight-record deploy/media-service -- ls -la /media/images
```

마이그레이션이 이미 적용된 경우 새로 실행한 `Migrating` 로그가 없어도 정상일 수 있습니다. 오류가 의심되면 필터를 빼고 해당 Pod의 전체 로그를 확인합니다.

헬스 체크는 **별도 터미널**에서 포트 포워딩을 실행한 상태로 확인합니다. `port-forward`는 자동 종료되지 않으며, 확인이 끝나면 `Ctrl+C`로 종료합니다.

```powershell
# 터미널 A: Media 서비스 포트 포워딩 유지
kubectl port-forward -n flight-record svc/media-service 8081:80
```

```powershell
# 터미널 B: 헬스 체크
curl.exe http://localhost:8081/actuator/health
```

Flight Record와 Weather 서비스도 터미널 A에서 각각 `svc/flight-record-service`, `svc/weather-service`로 바꾸어 같은 방식으로 확인합니다. 모든 서비스의 롤아웃이 성공하고 Pod가 `1/1 Running`이며, 세 백엔드의 헬스 체크가 `{"status":"UP"}`이면 기동 확인이 완료됩니다.

프론트엔드는 별도 터미널에서 `kubectl port-forward -n flight-record svc/frontend 8080:80`을 실행하고 `http://localhost:8080`으로 정적 화면 제공을 확인합니다. 

<br>

### Ingress 배포 (7단계 ⑤)

`k8s/ingress.yaml`을 AWS Load Balancer Controller가 읽어 인터넷용 ALB(`flight-record-prod-alb`)를 Public Subnet에 만들고, 경로별로 Pod IP에 직접 전달합니다. Prefix 규칙은 긴 경로부터 평가됩니다.

| 경로 | 대상 Service | ALB 헬스 체크 |
| --- | --- | --- |
| `/api/photo` | `media-service` | `/actuator/health/readiness` (Service annotation) |
| `/api/flight-records`, `/api/guest` | `flight-record-service` | `/actuator/health/readiness` (Service annotation) |
| `/api/weather` | `weather-service` | `/actuator/health/readiness` (Service annotation) |
| `/` | `frontend` | `/` (기본값) |

- LBC 기본값은 `scheme: internal`, `target-type: instance`이므로 `internet-facing`, `ip`를 명시합니다. (`instance`는 NodePort Service가 필요)
- `inbound-cidrs`로 내 공인 IP만 허용합니다. 애플리케이션 인증이 아직 없기 때문이며, IP가 바뀌면 값을 수정합니다. Argo CD를 등록한 뒤에는 수정한 내용을 `main`에 push해야 반영됩니다. (로컬에서 적용한 값은 Git 기준으로 되돌아감)
- LBC가 만드는 ALB에는 Terraform `default_tags`가 적용되지 않으므로 `tags` annotation으로 같은 태그를 붙입니다.

```powershell
kubectl apply -k k8s
kubectl get ingress -n flight-record -w   # ADDRESS에 ALB 주소가 나올 때까지 2~3분
```

ADDRESS가 나오면 `http://<ADDRESS>`로 접속합니다. DNS 전파에 1~2분이 더 걸릴 수 있습니다. 대상 상태는 EC2 콘솔의 대상 그룹 또는 `kubectl describe ingress -n flight-record flight-record` 이벤트로 확인합니다.

> 학습용 설정: 도메인과 ACM 인증서가 없어 HTTP(80)만 사용하며, 통신은 암호화되지 않습니다.

<br>

### 이미지 빌드 자동화와 배포 (8단계)

`main`에 `frontend/` 또는 `services/` 변경이 push되면 `.github/workflows/deploy.yml`이 이미지를 빌드해 ECR에 Push하고, `k8s/kustomization.yaml`의 `newTag`를 새 태그로 바꿔 커밋합니다. 클러스터 안의 Argo CD가 이 변경을 감지해 배포합니다. GitHub 호스팅 러너에는 EKS 접근 권한이 필요하지 않습니다. Actions 탭에서 수동 빌드(`workflow_dispatch`)도 가능합니다.

| 구성 | 내용 |
| --- | --- |
| CI 역할 `flight-record-prod-github-actions` | 계정의 기존 GitHub OIDC Provider를 신뢰하고, 이 리포지토리의 `main` 브랜치만 AssumeRole 허용 (PR·포크 불가) |
| 역할 권한 | `flight-record-prod/*` ECR Push만 허용 (클러스터 접근 권한 없음) |
| `build` job | frontend·백엔드 3개의 이미지 총 4개를 병렬 빌드, 태그는 커밋 해시 앞 7자리, ECR에 같은 태그가 있으면 건너뜀 (IMMUTABLE, 재실행 대비) |
| `update-tag` job | `newTag` 4개를 새 태그로 바꿔 `github-actions[bot]` 이름으로 커밋·push |
| Argo CD Application `flight-record` | `https://github.com/dlask913/flight-log-eks.git`의 `main:k8s/`를 같은 클러스터의 `flight-record` Namespace에 동기화 |

- OIDC sub는 리포지토리 설정에 따라 ID가 포함된 형식(`repo:<owner>@<id>/<repo>@<id>:ref:refs/heads/main`)이며, `gh api repos/<owner>/<repo>/actions/oidc/customization/sub`로 확인합니다.
- 기본 `GITHUB_TOKEN`으로 push한 커밋은 다른 workflow를 실행하지 않으므로 태그 커밋이 다시 빌드를 일으키지 않습니다. 트리거에서 `k8s/`를 제외해 매니페스트만 바꾼 경우에도 이미지를 다시 빌드하지 않습니다.
- 서비스 하나만 바뀌어도 네 이미지를 같은 커밋 해시로 다시 빌드해 태그를 하나로 맞춥니다.
- `k8s/` 매니페스트만 변경하면 빌드 없이 Argo CD가 반영합니다. Git 변경 감지는 주기적으로 수행되므로 push 직후에는 잠시 이전 상태가 보일 수 있습니다.

#### 최초 1회: CI 역할 생성

새 모듈을 추가했으므로 `init` 후 적용합니다. plan에는 IAM 역할과 역할 정책 2개가 추가되어야 합니다.

```powershell
terraform -chdir=terraform init
terraform -chdir=terraform plan
terraform -chdir=terraform apply
terraform -chdir=terraform output github_actions_role_arn   # workflow의 AWS_ROLE_ARN과 같은지 확인
```

#### Argo CD 설치와 Application 등록

프로젝트 루트에서 실행합니다. Namespace·DB Secret·EFS PVC와 ECR 이미지 준비를 먼저 완료하고, Git의 이미지 태그가 배포하려는 버전인지 확인합니다. Application을 등록하면 자동 동기화가 시작됩니다.

```powershell
$clusterName = terraform -chdir=terraform output -raw eks_cluster_name
$awsRegion = terraform -chdir=terraform output -raw region
aws eks update-kubeconfig --region $awsRegion --name $clusterName
kubectl config current-context
kubectl get nodes
```

대상 클러스터와 노드의 `Ready` 상태를 확인한 뒤 설치합니다. `argocd/values.yaml`은 Dex·Notifications를 끄고 ApplicationSet 복제본을 0으로 설정한 학습용 구성입니다. Controller·Repo Server·API Server·Redis에는 리소스 요청량과 메모리 제한을 지정합니다.

```powershell
helm repo add argo https://argoproj.github.io/argo-helm
helm repo update argo
helm search repo argo/argo-cd --versions
helm list -n argocd

$argoChartVersion = Read-Host '설치할 argo-cd Chart 버전 (이미 설치했다면 기존 버전)'
helm upgrade --install argocd argo/argo-cd `
  --namespace argocd --create-namespace `
  --version $argoChartVersion `
  --values argocd/values.yaml `
  --wait --timeout 10m

kubectl get pods -n argocd
kubectl apply -f argocd/application.yaml
kubectl get applications.argoproj.io -n argocd flight-record
```

#### Argo CD UI 접속

별도 터미널에서 실행하고 접속하는 동안 유지합니다.

```powershell
kubectl port-forward -n argocd svc/argocd-server 8082:80
```

브라우저에서 `http://localhost:8082`로 접속합니다. 현재 values의 `server.insecure: true`는 Argo CD 서버의 TLS를 끄는 설정이므로 UI는 로컬 port-forward로만 사용하며, 별도 ALB·Ingress를 만들지 않습니다.

첫 로그인 계정은 `admin`이며, 초기 비밀번호는 다음 명령으로 로컬에서 확인합니다. 이미 비밀번호를 변경했다면 변경한 값을 사용합니다.

```powershell
$initialPassword = kubectl get secret argocd-initial-admin-secret -n argocd -o jsonpath='{.data.password}'
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($initialPassword))
Remove-Variable initialPassword
```

초기 비밀번호를 문서나 Git에 저장하지 않습니다. 로그인 후 비밀번호를 변경하고 초기 비밀번호 Secret을 정리합니다.

#### 배포할 때마다

1. 코드를 커밋해 `main`에 push합니다.
2. Actions 탭에서 `build-and-update-tag`가 성공했는지 확인합니다.
3. GitHub의 `k8s/kustomization.yaml`에 새 이미지 태그가 커밋됐는지 확인합니다.
4. Argo CD UI에서 `flight-record`의 Sync 상태가 `Synced`, Health 상태가 `Healthy`인지 확인합니다. 반영된 Git revision이 해당 태그 갱신 커밋인지도 확인합니다.

필요하면 로컬에서 다음 명령으로 확인합니다. 아직 Git 변경을 감지하지 않았다면 UI의 Refresh로 다시 조회합니다.

```powershell
kubectl get applications.argoproj.io -n argocd flight-record `
  -o custom-columns='NAME:.metadata.name,SYNC:.status.sync.status,HEALTH:.status.health.status,REVISION:.status.sync.revision'
kubectl rollout status deployment/frontend -n flight-record
kubectl rollout status deployment/flight-record-service -n flight-record
kubectl rollout status deployment/media-service -n flight-record
kubectl rollout status deployment/weather-service -n flight-record
kubectl get deploy -n flight-record -o wide   # IMAGES 열의 태그 확인
```


> 학습용 설정: 역할 ARN과 계정 ID를 workflow에 직접 적고, Terraform 상태는 로컬에서 관리합니다.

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
- [AWS Load Balancer Controller: Ingress annotations](https://kubernetes-sigs.github.io/aws-load-balancer-controller/latest/guide/ingress/annotations/)
- [Spring Boot: Kubernetes Probes](https://docs.spring.io/spring-boot/reference/actuator/endpoints.html#actuator.endpoints.kubernetes-probes)
- [Spring Boot: Dockerfiles](https://docs.spring.io/spring-boot/reference/packaging/container-images/dockerfiles.html)
- [Amazon EFS CSI Driver: StorageClass Parameters](https://github.com/kubernetes-sigs/aws-efs-csi-driver/blob/master/docs/parameters.md)
- [GitHub: Configuring OpenID Connect in Amazon Web Services](https://docs.github.com/en/actions/how-tos/secure-your-work/security-harden-deployments/oidc-in-aws)
- [Argo CD: Helm Chart](https://github.com/argoproj/argo-helm/tree/main/charts/argo-cd)
- [Argo CD: Getting Started](https://argo-cd.readthedocs.io/en/stable/getting_started/)
- [Argo CD: Automated Sync Policy](https://argo-cd.readthedocs.io/en/stable/user-guide/auto_sync/)
