variable "project_name" {
  description = "리소스 이름 접두사"
  type        = string
  default     = "flight-record"
}

variable "environment" {
  description = "환경 이름"
  type        = string
  default     = "prod"
}

variable "aws_region" {
  description = "AWS 리전"
  type        = string
  default     = "us-west-2"
  nullable    = false

  validation {
    condition     = can(regex("^[a-z]{2}(-[a-z]+)+-[0-9]+$", var.aws_region))
    error_message = "aws_region은 us-west-2 같은 AWS 리전 이름 형식이어야 합니다."
  }
}

variable "aws_account_id" {
  description = "적용을 허용할 AWS 계정 ID"
  type        = string
  nullable    = false

  validation {
    condition     = can(regex("^[0-9]{12}$", var.aws_account_id))
    error_message = "aws_account_id는 12자리 숫자로 입력해야 합니다."
  }
}

variable "vpc_cidr" {
  description = "VPC CIDR"
  type        = string
  default     = "10.50.0.0/16"
  nullable    = false
}

variable "azs" {
  description = "사용할 가용 영역 (첫 번째 AZ에 NAT 배치)"
  type        = list(string)
  default     = ["us-west-2a", "us-west-2b"]
  nullable    = false

  validation {
    condition = alltrue([
      for az in var.azs : can(regex("^${var.aws_region}[a-z]$", az))
    ])
    error_message = "azs는 aws_region에 속하는 일반 가용 영역 이름이어야 합니다. 예: us-west-2의 us-west-2a, us-west-2b."
  }
}

variable "public_subnet_cidrs" {
  description = "AZ 순서대로 Public 서브넷 CIDR"
  type        = list(string)
  default     = ["10.50.1.0/24", "10.50.2.0/24"]
  nullable    = false
}

variable "app_subnet_cidrs" {
  description = "AZ 순서대로 App Private 서브넷 CIDR"
  type        = list(string)
  default     = ["10.50.11.0/24", "10.50.12.0/24"]
  nullable    = false
}

variable "db_subnet_cidrs" {
  description = "AZ 순서대로 DB Private 서브넷 CIDR"
  type        = list(string)
  default     = ["10.50.21.0/24", "10.50.22.0/24"]
  nullable    = false
}

variable "ecr_repository_names" {
  description = "ECR 저장소 이름 (배포 단위)"
  type        = list(string)
  default     = ["frontend", "flight-record-service", "media-service", "weather-service"]
  nullable    = false
}

variable "ecr_force_delete" {
  description = "destroy 시 이미지가 남아 있어도 저장소 삭제 (학습 환경용)"
  type        = bool
  default     = true
  nullable    = false
}

variable "eks_cluster_version" {
  description = "EKS Kubernetes 버전"
  type        = string
  default     = "1.37"
  nullable    = false
}

variable "eks_public_access_cidrs" {
  description = "EKS API 공개 엔드포인트 접근 허용 IP (terraform.tfvars에 입력)"
  type        = list(string)
  nullable    = false
}

variable "eks_cluster_log_types" {
  description = "EKS 컨트롤 플레인 로그 종류 (audit: 누가 무엇을 했는지, authenticator: IAM 인증 기록)"
  type        = list(string)
  default     = ["audit", "authenticator"]
  nullable    = false
}

variable "eks_addon_versions" {
  description = "EKS Add-on 버전 (클러스터 버전 업그레이드 시 함께 갱신)"
  type        = map(string)
  nullable    = false
  default = {
    "vpc-cni"                = "v1.23.3-eksbuild.2"
    "kube-proxy"             = "v1.37.0-eksbuild.39"
    "coredns"                = "v1.14.7-eksbuild.35"
    "eks-pod-identity-agent" = "v1.5.0-eksbuild.3"
    "metrics-server"         = "v0.9.1-eksbuild.2" # kubectl top, HPA용 리소스 메트릭
  }
}

variable "eks_efs_csi_addon_version" {
  description = "aws-efs-csi-driver Add-on 버전 (Pod Identity 연결 때문에 eks_addon_versions와 분리)"
  type        = string
  default     = "v4.0.0-eksbuild.1"
  nullable    = false
}

variable "eks_node_instance_types" {
  description = "EKS 노드 인스턴스 타입"
  type        = list(string)
  default     = ["t3.medium"]
  nullable    = false
}

variable "eks_node_min_size" {
  description = "EKS 노드 최소 수"
  type        = number
  default     = 2
  nullable    = false
}

variable "eks_node_desired_size" {
  description = "EKS 노드 희망 수 (실제로 띄우는 대수)"
  type        = number
  default     = 2
  nullable    = false
}

variable "eks_node_max_size" {
  description = "EKS 노드 최대 수"
  type        = number
  default     = 3
  nullable    = false
}

variable "db_engine_version" {
  description = "RDS PostgreSQL 버전 (마이너까지 고정)"
  type        = string
  default     = "18.7"
  nullable    = false
}

variable "db_instance_class" {
  description = "RDS 인스턴스 클래스"
  type        = string
  default     = "db.t4g.micro"
  nullable    = false
}

variable "github_oidc_subject" {
  description = "배포 Role을 사용할 GitHub 리포지토리·브랜치 (OIDC sub)"
  type        = string
  default     = "repo:dlask913@79985588/flight-log-eks@1484357180:ref:refs/heads/main"
}
