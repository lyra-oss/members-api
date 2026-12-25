module "repository" {
  source = "./modules/repository"

  approvers         = var.approvers
  retirement_app_id = var.retirement_app_id
}
