output "api_identifier" {
  description = "Audience to request and to validate."
  value       = auth0_resource_server.members.identifier
}

output "issuer" {
  description = "Issuer of the tokens; the trailing slash is part of it."
  value       = "https://${data.auth0_tenant.current.domain}/"
}

output "token_url" {
  description = "Where to request tokens."
  value       = "https://${data.auth0_tenant.current.domain}/oauth/token"
}
