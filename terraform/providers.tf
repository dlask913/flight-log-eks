provider "aws" {
  region              = var.aws_region
  allowed_account_ids = [var.aws_account_id] # 다른 계정에 잘못 적용되는 것 방지

  default_tags {
    tags = local.common_tags
  }
}
