# Added to infra/aws/modules/platform where the integration tests apply it to Floci: see floci_override.tf.
output "database_host" {
  value = local.database_host
}
