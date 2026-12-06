variable "name_prefix" {
  description = "IAM Role 등 리소스 이름 접두사"
  type        = string
  nullable    = false
}

variable "cluster_name" {
  description = "EKS 클러스터 이름"
  type        = string
  nullable    = false
}

variable "cluster_version" {
  description = "Kubernetes 버전"
  type        = string
  default     = "1.37"
  nullable    = false

  validation {
    condition     = can(regex("^1\\.[0-9]+$", var.cluster_version))
    error_message = "cluster_version은 1.37 같은 형식이어야 합니다."
  }
}

variable "subnet_ids" {
  description = "컨트롤 플레인 ENI와 노드를 배치할 서브넷 ID (App Private)"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.subnet_ids) >= 2
    error_message = "subnet_ids는 서로 다른 AZ의 서브넷 2개 이상이어야 합니다."
  }
}

variable "endpoint_public_access_cidrs" {
  description = "EKS API 공개 엔드포인트 접근 허용 CIDR"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.endpoint_public_access_cidrs) > 0
    error_message = "endpoint_public_access_cidrs에 허용할 CIDR을 1개 이상 입력해야 합니다."
  }

  validation {
    condition     = alltrue([for cidr in var.endpoint_public_access_cidrs : can(cidrnetmask(cidr))])
    error_message = "endpoint_public_access_cidrs는 올바른 IPv4 CIDR 목록이어야 합니다. 예: 203.0.113.10/32."
  }
}

variable "admin_principal_arns" {
  description = "클러스터 관리자 권한을 부여할 IAM 사용자/Role ARN"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.admin_principal_arns) > 0
    error_message = "admin_principal_arns에 관리자 ARN을 1개 이상 입력해야 합니다."
  }
}

variable "support_type" {
  description = "버전 지원 정책 (STANDARD: 추가 요금 없음, 표준 지원 종료 시 자동 업그레이드 / EXTENDED: 연장 지원 요금 발생)"
  type        = string
  default     = "STANDARD"
  nullable    = false

  validation {
    condition     = contains(["STANDARD", "EXTENDED"], var.support_type)
    error_message = "support_type은 STANDARD 또는 EXTENDED여야 합니다."
  }
}

variable "cluster_log_types" {
  description = "CloudWatch로 보낼 컨트롤 플레인 로그 종류"
  type        = list(string)
  default     = []
  nullable    = false

  validation {
    condition = alltrue([
      for t in var.cluster_log_types :
      contains(["api", "audit", "authenticator", "controllerManager", "scheduler"], t)
    ])
    error_message = "cluster_log_types는 api, audit, authenticator, controllerManager, scheduler 중에서 선택해야 합니다."
  }
}

variable "cluster_log_retention_days" {
  description = "컨트롤 플레인 로그 보존 일수"
  type        = number
  default     = 7
  nullable    = false
}

variable "addon_versions" {
  description = "Add-on 이름 => 고정 버전"
  type        = map(string)
  nullable    = false

  validation {
    condition = alltrue([
      for name in ["vpc-cni", "kube-proxy", "coredns", "eks-pod-identity-agent"] :
      contains(keys(var.addon_versions), name)
    ])
    error_message = "addon_versions에는 vpc-cni, kube-proxy, coredns, eks-pod-identity-agent가 모두 있어야 합니다."
  }
}

variable "node_instance_types" {
  description = "노드 인스턴스 타입"
  type        = list(string)
  default     = ["t3.medium"]
  nullable    = false
}

variable "node_min_size" {
  description = "노드 최소 수"
  type        = number
  default     = 2
  nullable    = false
}

variable "node_desired_size" {
  description = "노드 희망 수"
  type        = number
  default     = 2
  nullable    = false

  validation {
    condition     = var.node_desired_size >= var.node_min_size && var.node_desired_size <= var.node_max_size
    error_message = "node_desired_size는 node_min_size 이상, node_max_size 이하여야 합니다."
  }
}

variable "node_max_size" {
  description = "노드 최대 수"
  type        = number
  default     = 3
  nullable    = false
}

variable "node_disk_size" {
  description = "노드 루트 볼륨 크기(GiB)"
  type        = number
  default     = 20
  nullable    = false
}
