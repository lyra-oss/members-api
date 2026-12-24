# The application on AWS. A release is this root applied with the commit to run, once its image is in the registry
# (scripts/aws-release.sh).
module "registry" {
  source = "./modules/registry"
}

module "api" {
  source = "./modules/api"

  commit    = var.commit
  image_uri = "${module.registry.repository_url}:sha-${var.commit}"
  environment = {
    SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI = "https://dev-ukjpr4q6tsnlrp5h.us.auth0.com/"
  }
}
