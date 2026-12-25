# One environment on AWS: what its live versions share ("platform"), and one function for each of them ("service").
locals {
  # The token issuer of each environment. Production has no tenant yet (docs/release-plan.md).
  issuers = {
    staging = "https://dev-ukjpr4q6tsnlrp5h.us.auth0.com/"
  }
}

module "platform" {
  source = "../modules/platform"
}

module "service" {
  source   = "../modules/service"
  for_each = var.services

  major     = each.key
  release   = each.value.release
  commit    = each.value.commit
  image_uri = "${var.image_repository}:sha-${each.value.commit}"
  environment = {
    SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI = local.issuers[var.environment]
  }

  network            = module.platform.network
  database           = module.platform.database
  gateway            = module.platform.gateway
  migrations_project = module.platform.migrations_project
}
