# The image registry, in an account of its own, from which every environment pulls (docs/infrastructure.md).
module "registry" {
  source = "../modules/registry"

  environment_account_ids = var.environment_account_ids
}
