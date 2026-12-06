variable "name_prefix" {
  description = "리소스 Name 태그 접두사"
  type        = string
  nullable    = false
}

variable "vpc_cidr" {
  description = "VPC CIDR"
  type        = string
  nullable    = false

  validation {
    condition     = can(cidrnetmask(var.vpc_cidr))
    error_message = "vpc_cidr는 올바른 IPv4 CIDR이어야 합니다. 예: 10.50.0.0/16."
  }
}

variable "azs" {
  description = "사용할 가용 영역 (첫 번째 AZ에 NAT 배치)"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.azs) == 2 && length(distinct(var.azs)) == 2
    error_message = "azs는 서로 다른 가용 영역 2개여야 합니다."
  }
}

variable "public_subnet_cidrs" {
  description = "AZ 순서대로 Public 서브넷 CIDR"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.public_subnet_cidrs) == length(var.azs)
    error_message = "public_subnet_cidrs 개수는 azs 개수와 같아야 합니다."
  }

  validation {
    condition     = alltrue([for cidr in var.public_subnet_cidrs : can(cidrnetmask(cidr))])
    error_message = "public_subnet_cidrs는 올바른 IPv4 CIDR 목록이어야 합니다."
  }
}

variable "app_subnet_cidrs" {
  description = "AZ 순서대로 App Private 서브넷 CIDR"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.app_subnet_cidrs) == length(var.azs)
    error_message = "app_subnet_cidrs 개수는 azs 개수와 같아야 합니다."
  }

  validation {
    condition     = alltrue([for cidr in var.app_subnet_cidrs : can(cidrnetmask(cidr))])
    error_message = "app_subnet_cidrs는 올바른 IPv4 CIDR 목록이어야 합니다."
  }
}

variable "db_subnet_cidrs" {
  description = "AZ 순서대로 DB Private 서브넷 CIDR"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.db_subnet_cidrs) == length(var.azs)
    error_message = "db_subnet_cidrs 개수는 azs 개수와 같아야 합니다."
  }

  validation {
    condition     = alltrue([for cidr in var.db_subnet_cidrs : can(cidrnetmask(cidr))])
    error_message = "db_subnet_cidrs는 올바른 IPv4 CIDR 목록이어야 합니다."
  }
}
