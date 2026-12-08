variable "name_prefix" {
  type = string
}

variable "ecr_repository_arns" {
  description = "push를 허용할 ECR 저장소 ARN 목록"
  type        = list(string)
}

variable "github_oidc_subject" {
  description = "AssumeRole을 허용할 GitHub OIDC sub (리포지토리·브랜치)"
  type        = string
}
