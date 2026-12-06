# 루트 Provider도 모의 처리하여 리전·계정 입력 규칙만 확인합니다.
mock_provider "aws" {
  # EKS 관리자 Access Entry가 참조하는 호출자 ARN도 유효한 형식으로 고정합니다.
  mock_data "aws_caller_identity" {
    defaults = {
      account_id = "123456789012"
      arn        = "arn:aws:iam::123456789012:user/terraform-test"
      user_id    = "terraform-test"
    }
  }

  # 임의 문자열 대신 IAM 정책의 JSON 형식을 만족하는 테스트 값을 반환합니다.
  # 실제 IAM 정책 내용의 검증은 이 입력값 검증 테스트의 범위에 포함하지 않습니다.
  mock_data "aws_iam_policy_document" {
    defaults = {
      json = jsonencode({
        Version   = "2012-10-17"
        Statement = []
      })
    }
  }
}

variables {
  aws_account_id          = "123456789012"
  eks_public_access_cidrs = ["203.0.113.10/32"] # 문서·테스트용 예약 대역 (RFC 5737)
}

run "valid_root" {
  command = plan
}

run "wrong_region_azs" {
  command = plan
  variables {
    aws_region = "ap-northeast-2"
  }
  expect_failures = [var.azs]
}

run "invalid_region" {
  command = plan
  variables {
    aws_region = "not-a-region"
  }
  expect_failures = [var.aws_region]
}

run "invalid_account_id" {
  command = plan
  variables {
    aws_account_id = "1234"
  }
  expect_failures = [var.aws_account_id]
}

