output "test_client_id" {
  description = "Client ID the tests request tokens with."
  value       = auth0_client.test.client_id
}

output "test_user_passwords" {
  description = "Password of each test user, by email."
  value       = { for email, password in random_password.test : email => password.result }
  sensitive   = true
}
