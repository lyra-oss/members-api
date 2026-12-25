output "endpoint" {
  description = "The API's base URL, without the context path."
  value       = module.platform.endpoint
}

output "services" {
  description = "What runs, to be changed one version at a time."
  value       = var.services
}
