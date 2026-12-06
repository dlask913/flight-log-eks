resource "aws_db_subnet_group" "this" {
  name       = "${var.name_prefix}-db-subnet-group"
  subnet_ids = var.subnet_ids # DB Private A, B

  tags = { Name = "${var.name_prefix}-db-subnet-group" }
}

# ---------- Security group ----------
resource "aws_security_group" "db" {
  name        = "${var.name_prefix}-rds-sg"
  description = "RDS PostgreSQL - allow 5432 from EKS only"
  vpc_id      = var.vpc_id

  tags = { Name = "${var.name_prefix}-rds-sg" }
  # egress 미정의: RDS는 외부로 먼저 연결하지 않음
}

resource "aws_vpc_security_group_ingress_rule" "db_from_allowed" {
  for_each = toset(var.allowed_security_group_ids)

  security_group_id            = aws_security_group.db.id
  referenced_security_group_id = each.value
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
  description                  = "PostgreSQL from EKS cluster security group"
}

# ---------- RDS ----------
resource "aws_db_instance" "this" {
  identifier     = "${var.name_prefix}-postgres"
  engine         = "postgres"
  engine_version = var.engine_version
  instance_class = var.instance_class

  allocated_storage = var.allocated_storage
  storage_type      = "gp3"
  storage_encrypted = true

  username                    = var.master_username
  manage_master_user_password = true # 비밀번호를 Secrets Manager에 자동 생성·보관

  db_subnet_group_name   = aws_db_subnet_group.this.name
  vpc_security_group_ids = [aws_security_group.db.id]
  availability_zone      = var.availability_zone
  multi_az               = false
  publicly_accessible    = false

  backup_retention_period    = var.backup_retention_days
  auto_minor_version_upgrade = false # 버전은 변수로 고정
  copy_tags_to_snapshot      = true

  # 학습 환경: destroy가 막히지 않도록
  deletion_protection = false
  skip_final_snapshot = true
  apply_immediately   = true

  tags = { Name = "${var.name_prefix}-postgres" }
}
