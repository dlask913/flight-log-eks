# terraform.tfvars로 복사한 뒤 값을 채워 사용합니다.
aws_account_id = "<AWS 계정 ID>"

# EKS API 공개 엔드포인트에 접근할 내 공인 IP (확인: https://checkip.amazonaws.com)
eks_public_access_cidrs = ["<내 공인 IP>/32"]
