output "api_identifier" {
  description = "Audience to request and to validate."
  value       = auth0_resource_server.members.identifier
}

output "test_client_id" {
  description = "Client ID the tests request tokens with."
  value       = auth0_client.test.client_id
}
