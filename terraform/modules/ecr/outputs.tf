output "repository_urls" {
  description = "서비스 이름 => 저장소 URL"
  value       = { for name, repo in aws_ecr_repository.this : name => repo.repository_url }
}

output "repository_arns" {
  description = "서비스 이름 => 저장소 ARN"
  value       = { for name, repo in aws_ecr_repository.this : name => repo.arn }
}