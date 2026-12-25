# Added to infra/aws/environment where the integration tests apply it to Floci.
output "database_host" {
  description = "The name RDS gave the database, which the slowed connection to it takes."
  value       = module.platform.database_host
}
