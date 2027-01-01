# The deploy script reads both from the last run of a deployment that applied (scripts/aws-stack.sh).
output "endpoint" {
  type        = string
  description = "The API's base URL, without the context path."
  value       = component.environment.endpoint
}

output "services" {
  type        = map(object({ release = string, commit = string }))
  description = "What runs, to be changed one version at a time."
  value       = component.environment.services
}
