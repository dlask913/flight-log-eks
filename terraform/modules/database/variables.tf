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
  description = "DB Subnet Group에 등록할 서브넷 ID (DB Private)"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.subnet_ids) >= 2
    error_message = "subnet_ids는 서로 다른 AZ의 서브넷 2개 이상이어야 합니다."
  }
}

variable "availability_zone" {
  description = "RDS 인스턴스를 배치할 AZ (Single-AZ)"
  type        = string
  nullable    = false
}

variable "allowed_security_group_ids" {
  description = "5432 포트 접근을 허용할 보안 그룹 ID (EKS 클러스터 보안 그룹)"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.allowed_security_group_ids) > 0
    error_message = "allowed_security_group_ids에 보안 그룹 ID를 1개 이상 입력해야 합니다."
  }
}

variable "engine_version" {
  description = "PostgreSQL 버전 (마이너까지 고정)"
  type        = string
  default     = "18.7"
  nullable    = false

  validation {
    condition     = can(regex("^[0-9]+\\.[0-9]+$", var.engine_version))
    error_message = "engine_version은 18.7 같은 메이저.마이너 형식이어야 합니다."
  }
}

variable "instance_class" {
  description = "RDS 인스턴스 클래스"
  type        = string
  default     = "db.t4g.micro"
  nullable    = false

  validation {
    condition     = can(regex("^db\\.", var.instance_class))
    error_message = "instance_class는 db.t4g.micro 같은 형식이어야 합니다."
  }
}

variable "allocated_storage" {
  description = "스토리지 크기(GiB)"
  type        = number
  default     = 20
  nullable    = false

  validation {
    condition     = var.allocated_storage >= 20
    error_message = "allocated_storage는 20 이상이어야 합니다."
  }
}

variable "master_username" {
  description = "마스터 계정 이름 (서비스 계정은 애플리케이션 배포 단계에서 별도 생성)"
  type        = string
  default     = "dbadmin"
  nullable    = false

  validation {
    condition     = can(regex("^[A-Za-z][A-Za-z0-9_]{0,62}$", var.master_username))
    error_message = "master_username은 영문으로 시작하고 영문·숫자·밑줄만 사용해야 합니다."
  }
}

variable "backup_retention_days" {
  description = "자동 백업 보존 일수 (0이면 자동 백업과 시점 복구 비활성화)"
  type        = number
  default     = 1
  nullable    = false

  validation {
    condition     = var.backup_retention_days >= 0 && var.backup_retention_days <= 35
    error_message = "backup_retention_days는 0~35 사이여야 합니다."
  }
}
