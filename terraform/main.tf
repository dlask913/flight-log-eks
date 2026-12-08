module "network" {
  source = "./modules/network"

  name_prefix         = local.name_prefix
  vpc_cidr            = var.vpc_cidr
  azs                 = var.azs
  public_subnet_cidrs = var.public_subnet_cidrs
  app_subnet_cidrs    = var.app_subnet_cidrs
  db_subnet_cidrs     = var.db_subnet_cidrs
}

module "ecr" {
  source = "./modules/ecr"

  name_prefix      = local.name_prefix
  repository_names = var.ecr_repository_names
  force_delete     = var.ecr_force_delete
}

module "eks" {
  source = "./modules/eks"

  name_prefix                  = local.name_prefix
  cluster_name                 = "${local.name_prefix}-eks"
  cluster_version              = var.eks_cluster_version
  subnet_ids                   = module.network.app_subnet_ids
  endpoint_public_access_cidrs = var.eks_public_access_cidrs
  admin_principal_arns         = [data.aws_caller_identity.current.arn]
  cluster_log_types            = var.eks_cluster_log_types
  addon_versions               = var.eks_addon_versions
  node_instance_types          = var.eks_node_instance_types
  node_min_size                = var.eks_node_min_size
  node_desired_size            = var.eks_node_desired_size
  node_max_size                = var.eks_node_max_size
}

module "database" {
  source = "./modules/database"

  name_prefix                = local.name_prefix
  vpc_id                     = module.network.vpc_id
  subnet_ids                 = module.network.db_subnet_ids
  availability_zone          = var.azs[0] # AZ-A (문서 설계)
  allowed_security_group_ids = [module.eks.cluster_security_group_id]
  engine_version             = var.db_engine_version
  instance_class             = var.db_instance_class
}

module "efs" {
  source = "./modules/efs"

  name_prefix                = local.name_prefix
  vpc_id                     = module.network.vpc_id
  subnet_ids                 = module.network.app_subnet_ids
  allowed_security_group_ids = [module.eks.cluster_security_group_id]
}

module "cluster_addons" {
  source = "./modules/cluster-addons"

  cluster_name          = module.eks.cluster_name
  efs_csi_addon_version = var.eks_efs_csi_addon_version

  # 처음부터 apply할 때 노드 그룹이 준비된 뒤 Add-on을 만들도록
  depends_on = [module.eks]
}

module "github_actions" {
  source = "./modules/github-actions"

  name_prefix         = local.name_prefix
  ecr_repository_arns = values(module.ecr.repository_arns)
  github_oidc_subject = var.github_oidc_subject
}
