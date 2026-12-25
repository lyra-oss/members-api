output "repository_url" {
  description = "Where the images of releases go."
  value       = module.registry.repository_url
}

output "push_role_arn" {
  description = "The role with which CI pushes an image."
  value       = module.registry.push_role_arn
}
