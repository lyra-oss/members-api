# Added to infra/aws/modules/platform where the integration tests apply it to Floci: see floci_override.tf.
output "database_host" {
  value = aws_rds_cluster.this.endpoint
}

data "aws_secretsmanager_secret_version" "owner" {
  secret_id = local.owner_secret_arn
}

locals {
  owner = jsondecode(data.aws_secretsmanager_secret_version.owner.secret_string)
}
