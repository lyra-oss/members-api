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
