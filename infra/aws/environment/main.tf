# One environment on AWS: what its live versions share ("platform"), and one function for each of them ("service").
locals {
  # The token issuers pinned here. Production has no tenant yet: its workspace gives it (variable "issuer").
  issuers = {
    staging = "https://dev-ukjpr4q6tsnlrp5h.us.auth0.com/"
  }
  issuer = lookup(local.issuers, var.environment, var.issuer)
}

module "platform" {
  source = "../modules/platform"

  database_instance_class = var.database_instance_class
  database_multi_az       = var.database_multi_az
  database_reader         = var.database_reader
}

module "service" {
  source   = "../modules/service"
  for_each = var.services

  major     = each.key
  release   = each.value.release
  commit    = each.value.commit
  image_uri = "${var.image_repository}:sha-${each.value.commit}"
  environment = {
    SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI = local.issuer
  }

  network            = module.platform.network
  database           = module.platform.database
  gateway            = module.platform.gateway
  migrations_project = module.platform.migrations_project
}
