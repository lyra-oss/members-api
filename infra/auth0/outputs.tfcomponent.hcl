output "issuer" {
  type        = string
  description = "Issuer of the tokens; the trailing slash is part of it."
  value       = component.tenant.issuer
}

output "token_url" {
  type  = string
  value = component.tenant.token_url
}

output "audience" {
  type  = string
  value = component.tenant.api_identifier
}

output "consumer_client_ids" {
  type        = map(string)
  description = "The client ID of each consumer, by name."
  value       = component.tenant.consumer_client_ids
}
