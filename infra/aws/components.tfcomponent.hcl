component "environment" {
  source = "./modules/environment"

  inputs = {
    environment      = var.environment
    issuer           = var.issuer
    image_repository = var.image_repository
    services         = var.services
  }

  providers = {
    aws       = provider.aws.this
    terraform = provider.terraform.this
  }
}
