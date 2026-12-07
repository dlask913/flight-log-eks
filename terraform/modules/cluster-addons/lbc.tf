# ---------- AWS Load Balancer Controller ----------
# 정책 원본: kubernetes-sigs/aws-load-balancer-controller v3.7.1 docs/install/iam_policy.json
# LBC 버전을 올릴 때 이 파일도 해당 태그의 정책으로 교체
resource "aws_iam_policy" "lbc" {
  name   = "${var.cluster_name}-aws-lbc"
  policy = file("${path.module}/policies/aws-load-balancer-controller-v3.7.1.json")
}

resource "aws_iam_role" "lbc" {
  name               = "${var.cluster_name}-aws-lbc"
  assume_role_policy = data.aws_iam_policy_document.pod_identity_trust.json
}

resource "aws_iam_role_policy_attachment" "lbc" {
  role       = aws_iam_role.lbc.name
  policy_arn = aws_iam_policy.lbc.arn
}

# helm으로 만들 ServiceAccount(kube-system/aws-load-balancer-controller)에 역할 연결
resource "aws_eks_pod_identity_association" "lbc" {
  cluster_name    = var.cluster_name
  namespace       = "kube-system"
  service_account = "aws-load-balancer-controller"
  role_arn        = aws_iam_role.lbc.arn
}
