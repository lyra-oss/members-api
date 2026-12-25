# The image registry, in an account of its own, from which every environment pulls (README, "Infrastructure").
module "registry" {
  source = "../modules/registry"

  environment_account_ids = var.environment_account_ids
}
