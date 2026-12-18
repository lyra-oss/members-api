output "test_client_id" {
  value = module.test_users.test_client_id
}

output "test_user_passwords" {
  description = "Password of each test user, by email."
  value       = module.test_users.test_user_passwords
  sensitive   = true
}
