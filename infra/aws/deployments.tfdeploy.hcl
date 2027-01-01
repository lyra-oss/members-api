# One deployment for each environment, each in an AWS account of its own. They differ in the account and in the token
# issuer alone. What runs comes from releases.tfdeploy.hcl, which scripts/release/Deploy.java writes before it uploads:
# without it the configuration is not valid, so that no upload removes a version by chance.
identity_token "aws" {
  audience = ["aws.workload.identity"]
}

deployment "staging" {
  inputs = {
    environment      = "staging"
    account          = "000000000000" # Staging's account, once it exists (docs/infrastructure.md).
    identity_token   = identity_token.aws.jwt
    issuer           = null
    image_repository = local.image_repository
    services         = local.services.staging
  }
}
