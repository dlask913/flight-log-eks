# 루트 Provider도 모의 처리하여 리전·계정 입력 규칙만 확인합니다.
mock_provider "aws" {}

variables {
  aws_account_id = "123456789012"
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

