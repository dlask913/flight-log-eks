output "lbc_role_arn" {
  description = "AWS Load Balancer Controller가 사용하는 IAM 역할"
  value       = aws_iam_role.lbc.arn
}

output "efs_csi_role_arn" {
  description = "EFS CSI 컨트롤러가 사용하는 IAM 역할"
  value       = aws_iam_role.efs_csi.arn
}

output "container_log_group_name" {
  description = "Fluent Bit이 컨테이너 로그를 보내는 CloudWatch 로그 그룹"
  value       = aws_cloudwatch_log_group.containers.name
}
