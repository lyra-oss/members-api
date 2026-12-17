data "auth0_tenant" "current" {}

output "issuer" {
  description = "Issuer of the tokens; the trailing slash is part of it."
  value       = "https://${data.auth0_tenant.current.domain}/"
}

output "token_url" {
  value = "https://${data.auth0_tenant.current.domain}/oauth/token"
}

output "audience" {
  value = module.tenant.api_identifier
}

output "test_client_id" {
  value = module.tenant.test_client_id
}

output "test_user_passwords" {
  description = "Password of each test user, by email."
  value       = { for email, password in random_password.test_users : email => password.result }
  sensitive   = true
}
