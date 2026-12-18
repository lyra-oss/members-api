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

resource "auth0_tenant" "this" {
  friendly_name = "Lyra"
  # Where the password grant, which the tests use, looks users up.
  default_directory = auth0_connection.users.name
}

resource "auth0_attack_protection" "this" {
  brute_force_protection {
    enabled = true
  }
}
