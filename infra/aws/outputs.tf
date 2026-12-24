output "repository_url" {
  description = "Where CI pushes the image."
  value       = module.registry.repository_url
}

output "push_role_arn" {
  description = "The role with which CI pushes the image."
  value       = module.registry.push_role_arn
}

output "commit" {
  description = "The commit that runs."
  value       = var.commit
}

output "endpoint" {
  description = "The API's base URL, without the context path."
  value       = module.api.endpoint
}
