# Added to infra/aws where the integration tests apply it to Floci.
output "database_host" {
  description = "The name RDS gave the database, which the slowed connection to it takes."
  value       = module.api.database_host
}
