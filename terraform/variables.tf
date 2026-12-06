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
  default     = ["frontend", "flight-record-service", "media-service"]
  nullable    = false
}

variable "ecr_force_delete" {
  description = "destroy 시 이미지가 남아 있어도 저장소 삭제 (학습 환경용)"
  type        = bool
  default     = true
  nullable    = false
}
