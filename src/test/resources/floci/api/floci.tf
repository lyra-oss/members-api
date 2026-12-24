# Added to infra/aws/modules/api where the integration tests apply it to Floci: see floci_override.tf.
data "aws_secretsmanager_secret_version" "owner" {
  secret_id = local.owner_secret_arn
}

locals {
  owner = jsondecode(data.aws_secretsmanager_secret_version.owner.secret_string)
}
