output "repository_url" {
  description = "Where the images of releases go."
  value       = module.registry.repository_url
}

output "retire_role_arn" {
  description = "The role with which the retirement of a version deletes its images."
  value       = module.registry.retire_role_arn
}

output "push_role_arn" {
  description = "The role with which CI pushes an image."
  value       = module.registry.push_role_arn
}
