output "lbc_role_arn" {
  description = "AWS Load Balancer Controller가 사용하는 IAM 역할"
  value       = aws_iam_role.lbc.arn
}

output "efs_csi_role_arn" {
  description = "EFS CSI 컨트롤러가 사용하는 IAM 역할"
  value       = aws_iam_role.efs_csi.arn
}
