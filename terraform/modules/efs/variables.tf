variable "name_prefix" {
  description = "리소스 이름 접두사"
  type        = string
  nullable    = false
}

variable "vpc_id" {
  description = "보안 그룹을 만들 VPC ID"
  type        = string
  nullable    = false
}

variable "subnet_ids" {
  description = "Mount Target을 만들 서브넷 ID (App Private, AZ별 1개)"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.subnet_ids) >= 2
    error_message = "subnet_ids는 서로 다른 AZ의 서브넷 2개 이상이어야 합니다."
  }
}

variable "allowed_security_group_ids" {
  description = "NFS(2049) 접근을 허용할 보안 그룹 ID (EKS 클러스터 보안 그룹)"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.allowed_security_group_ids) > 0
    error_message = "allowed_security_group_ids에 보안 그룹 ID를 1개 이상 입력해야 합니다."
  }
}

variable "transition_to_ia" {
  description = "마지막 접근 후 IA 스토리지로 옮기는 시점"
  type        = string
  default     = "AFTER_30_DAYS"
  nullable    = false

  validation {
    condition = contains([
      "AFTER_1_DAY", "AFTER_7_DAYS", "AFTER_14_DAYS", "AFTER_30_DAYS",
      "AFTER_60_DAYS", "AFTER_90_DAYS", "AFTER_180_DAYS", "AFTER_270_DAYS", "AFTER_365_DAYS",
    ], var.transition_to_ia)
    error_message = "transition_to_ia는 AFTER_1_DAY ~ AFTER_365_DAYS 중 하나여야 합니다."
  }
}

variable "backup_enabled" {
  description = "AWS Backup 자동 백업 사용 여부 (학습용 기본값: 끔)"
  type        = bool
  default     = false
  nullable    = false
}
