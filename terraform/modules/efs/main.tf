resource "aws_efs_file_system" "this" {
  creation_token   = "${var.name_prefix}-efs"
  encrypted        = true
  performance_mode = "generalPurpose"
  throughput_mode  = "elastic"

  lifecycle_policy {
    transition_to_ia = var.transition_to_ia
  }

  tags = { Name = "${var.name_prefix}-efs" }
}

# 학습용: 기본값은 자동 백업 끔
resource "aws_efs_backup_policy" "this" {
  file_system_id = aws_efs_file_system.this.id

  backup_policy {
    status = var.backup_enabled ? "ENABLED" : "DISABLED"
  }
}

# ---------- Security group ----------
resource "aws_security_group" "efs" {
  name        = "${var.name_prefix}-efs-sg"
  description = "EFS - allow NFS 2049 from EKS only"
  vpc_id      = var.vpc_id

  tags = { Name = "${var.name_prefix}-efs-sg" }
}

resource "aws_vpc_security_group_ingress_rule" "nfs_from_allowed" {
  for_each = toset(var.allowed_security_group_ids)

  security_group_id            = aws_security_group.efs.id
  referenced_security_group_id = each.value
  ip_protocol                  = "tcp"
  from_port                    = 2049
  to_port                      = 2049
  description                  = "NFS from EKS cluster security group"
}

# ---------- Mount targets (App Private A, B) ----------
# 서브넷 ID가 apply 전에 정해지지 않을 수 있어 for_each 대신 count 사용
resource "aws_efs_mount_target" "this" {
  count = length(var.subnet_ids)

  file_system_id  = aws_efs_file_system.this.id
  subnet_id       = var.subnet_ids[count.index]
  security_groups = [aws_security_group.efs.id]
}
