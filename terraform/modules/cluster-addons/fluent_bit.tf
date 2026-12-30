# ---------- Fluent Bit (컨테이너 로그 → CloudWatch Logs) ----------
# helm(eks/aws-for-fluent-bit)으로 설치. 값: observability/aws-for-fluent-bit-values.yaml
resource "aws_cloudwatch_log_group" "containers" {
  name              = "/aws/eks/${var.cluster_name}/containers"
  retention_in_days = var.container_log_retention_days
}

# 로그 그룹은 Terraform이 만들므로 스트림 생성과 쓰기 권한만 부여
data "aws_iam_policy_document" "fluent_bit" {
  statement {
    effect    = "Allow"
    actions   = ["logs:CreateLogStream", "logs:PutLogEvents"]
    resources = [aws_cloudwatch_log_group.containers.arn, "${aws_cloudwatch_log_group.containers.arn}:*"]
  }
}

resource "aws_iam_role" "fluent_bit" {
  name               = "${var.cluster_name}-fluent-bit"
  assume_role_policy = data.aws_iam_policy_document.pod_identity_trust.json
}

resource "aws_iam_role_policy" "fluent_bit" {
  name   = "cloudwatch-logs"
  role   = aws_iam_role.fluent_bit.id
  policy = data.aws_iam_policy_document.fluent_bit.json
}

# helm으로 만들 ServiceAccount(kube-system/aws-for-fluent-bit)에 역할 연결
resource "aws_eks_pod_identity_association" "fluent_bit" {
  cluster_name    = var.cluster_name
  namespace       = "kube-system"
  service_account = "aws-for-fluent-bit"
  role_arn        = aws_iam_role.fluent_bit.arn
}
