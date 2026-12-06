variable "name_prefix" {
  description = "저장소 이름 접두사"
  type        = string
  nullable    = false
}

variable "repository_names" {
  description = "생성할 저장소 이름 목록"
  type        = list(string)
  nullable    = false

  validation {
    condition     = length(var.repository_names) == length(distinct(var.repository_names))
    error_message = "repository_names에 중복된 이름이 있습니다."
  }
}

variable "image_tag_mutability" {
  description = "이미지 태그 덮어쓰기 허용 여부 (MUTABLE / IMMUTABLE)"
  type        = string
  default     = "IMMUTABLE"

  validation {
    condition     = contains(["MUTABLE", "IMMUTABLE"], var.image_tag_mutability)
    error_message = "image_tag_mutability는 MUTABLE 또는 IMMUTABLE이어야 합니다."
  }
}

variable "force_delete" {
  description = "이미지가 남아 있어도 destroy 시 저장소 삭제"
  type        = bool
  default     = false
}

variable "max_image_count" {
  description = "저장소별 보관할 최대 이미지 수"
  type        = number
  default     = 10
}

variable "untagged_expire_days" {
  description = "태그 없는 이미지 보관 일수"
  type        = number
  default     = 7
}