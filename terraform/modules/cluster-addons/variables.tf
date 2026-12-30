variable "cluster_name" {
  description = "EKS 클러스터 이름"
  type        = string
  nullable    = false
}

variable "efs_csi_addon_version" {
  description = "aws-efs-csi-driver Add-on 버전 (클러스터 버전 업그레이드 시 함께 갱신)"
  type        = string
  nullable    = false

  validation {
    condition     = can(regex("^v[0-9]+\\.[0-9]+\\.[0-9]+-eksbuild\\.[0-9]+$", var.efs_csi_addon_version))
    error_message = "efs_csi_addon_version은 v4.0.0-eksbuild.1 같은 형식이어야 합니다."
  }
}

variable "container_log_retention_days" {
  description = "컨테이너 로그 보존 일수 (CloudWatch Logs)"
  type        = number
  default     = 7
  nullable    = false
}
