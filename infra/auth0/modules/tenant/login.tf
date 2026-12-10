# Accounts are created by an administrator: there is no self sign-up.
resource "auth0_connection" "users" {
  name     = "lyra-users"
  strategy = "auth0"

  options {
    disable_signup         = true
    brute_force_protection = true
    password_policy        = "good"
  }
}

# Stands in for the Keycloak test client: a public client that exchanges a username and password for a token.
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

resource "auth0_connection_clients" "users" {
  connection_id   = auth0_connection.users.id
  enabled_clients = [auth0_client.test.id, var.management_client_id]
}

resource "auth0_tenant" "this" {
  friendly_name = "Lyra"
  # The password grant looks users up here.
  default_directory = auth0_connection.users.name
}

resource "auth0_attack_protection" "this" {
  brute_force_protection {
    enabled = true
  }
}
