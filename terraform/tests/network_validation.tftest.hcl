# 모의 Provider와 plan만 사용하므로 AWS 인증과 실제 리소스 생성이 필요 없습니다.
mock_provider "aws" {}

variables {
  name_prefix         = "validation-test"
  vpc_cidr            = "10.50.0.0/16"
  azs                 = ["us-west-2a", "us-west-2b"]
  public_subnet_cidrs = ["10.50.1.0/24", "10.50.2.0/24"]
  app_subnet_cidrs    = ["10.50.11.0/24", "10.50.12.0/24"]
  db_subnet_cidrs     = ["10.50.21.0/24", "10.50.22.0/24"]
}

run "valid_network" {
  command = plan

  module {
    source = "./modules/network"
  }

  assert {
    condition     = length(output.public_subnet_ids) == 2 && length(output.app_subnet_ids) == 2 && length(output.db_subnet_ids) == 2
    error_message = "기존 구조대로 용도별 서브넷 2개씩을 계획해야 합니다."
  }
}

run "duplicate_azs" {
  command = plan

  module {
    source = "./modules/network"
  }

  variables {
    azs = ["us-west-2a", "us-west-2a"]
  }

  expect_failures = [var.azs]
}

run "too_many_azs" {
  command = plan

  module {
    source = "./modules/network"
  }

  variables {
    azs = ["us-west-2a", "us-west-2b", "us-west-2c"]
  }

  expect_failures = [var.azs]
}

run "missing_public_cidr" {
  command = plan

  module {
    source = "./modules/network"
  }

  variables {
    public_subnet_cidrs = ["10.50.1.0/24"]
  }

  expect_failures = [var.public_subnet_cidrs]
}

run "extra_app_cidr" {
  command = plan

  module {
    source = "./modules/network"
  }

  variables {
    app_subnet_cidrs = ["10.50.11.0/24", "10.50.12.0/24", "10.50.13.0/24"]
  }

  expect_failures = [var.app_subnet_cidrs]
}

run "missing_db_cidr" {
  command = plan

  module {
    source = "./modules/network"
  }

  variables {
    db_subnet_cidrs = ["10.50.21.0/24"]
  }

  expect_failures = [var.db_subnet_cidrs]
}

run "invalid_vpc_cidr" {
  command = plan

  module {
    source = "./modules/network"
  }

  variables {
    vpc_cidr = "10.50.0.0/99"
  }

  expect_failures = [var.vpc_cidr]
}

run "ipv6_vpc_cidr" {
  command = plan

  module {
    source = "./modules/network"
  }

  variables {
    vpc_cidr = "2001:db8::/64"
  }

  expect_failures = [var.vpc_cidr]
}

run "invalid_public_cidr" {
  command = plan

  module {
    source = "./modules/network"
  }

  variables {
    public_subnet_cidrs = ["10.50.1.0/24", "not-a-cidr"]
  }

  expect_failures = [var.public_subnet_cidrs]
}

run "ipv6_app_cidr" {
  command = plan

  module {
    source = "./modules/network"
  }

  variables {
    app_subnet_cidrs = ["10.50.11.0/24", "2001:db8::/64"]
  }

  expect_failures = [var.app_subnet_cidrs]
}

run "null_db_cidr" {
  command = plan

  module {
    source = "./modules/network"
  }

  variables {
    db_subnet_cidrs = ["10.50.21.0/24", null]
  }

  expect_failures = [var.db_subnet_cidrs]
}

