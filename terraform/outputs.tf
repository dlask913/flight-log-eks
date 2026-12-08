output "account_id" {
  value = data.aws_caller_identity.current.account_id
}

output "region" {
  value = data.aws_region.current.region
}

output "vpc_id" {
  value = module.network.vpc_id
}

output "public_subnet_ids" {
  value = module.network.public_subnet_ids
}

output "app_subnet_ids" {
  value = module.network.app_subnet_ids
}

output "db_subnet_ids" {
  value = module.network.db_subnet_ids
}

output "ecr_repository_urls" {
  value = module.ecr.repository_urls
}

output "eks_cluster_name" {
  value = module.eks.cluster_name
}

output "eks_cluster_security_group_id" {
  value = module.eks.cluster_security_group_id
}

output "db_endpoint" {
  value = module.database.endpoint
}

output "db_master_user_secret_arn" {
  value = module.database.master_user_secret_arn
}

output "efs_file_system_id" {
  value = module.efs.file_system_id
}

output "github_actions_role_arn" {
  value = module.github_actions.role_arn
}
