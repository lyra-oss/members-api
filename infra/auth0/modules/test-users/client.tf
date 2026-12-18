# A public client that exchanges a username and password for a token: for the black-box tests only.
resource "auth0_client" "test" {
  name            = "members-api-test"
  description     = "Automated tests only: password grant"
  app_type        = "native"
  grant_types     = ["password"]
  is_first_party  = true
  oidc_conformant = true

  jwt_configuration {
    alg = "RS256"
  }
}

resource "auth0_client_credentials" "test" {
  client_id             = auth0_client.test.id
  authentication_method = "none"
}

# One link each, not the connection's whole list: the tenant module owns the connection and must not be overridden.
resource "auth0_connection_client" "test" {
  connection_id = data.auth0_connection.users.id
  client_id     = auth0_client.test.id
}

resource "auth0_connection_client" "management" {
  connection_id = data.auth0_connection.users.id
  client_id     = var.management_client_id
}
