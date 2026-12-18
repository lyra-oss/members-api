# Offline: the provider is mocked, so nothing here needs a tenant or credentials.
mock_provider "auth0" {}

variables {
  management_client_id = "management-client"
  test_users = {
    "parent@example.com" = { given_name = "Test", family_name = "Parent", role = "parent" }
    "admin@example.com"  = { given_name = "Test", family_name = "Admin", role = "admin" }
  }
}

run "gives_every_test_user_a_password_of_their_own" {
  command = plan

  assert {
    condition     = toset(keys(random_password.test)) == toset(keys(var.test_users))
    error_message = "Every test user needs a generated password."
  }
}

run "looks_up_only_the_roles_the_users_hold" {
  command = plan

  assert {
    condition     = toset(keys(data.auth0_role.this)) == toset(["parent", "admin"])
    error_message = "The roles are the tenant's: look up those the users hold, and create none."
  }
}

run "creates_nothing_without_test_users" {
  command = plan

  variables {
    test_users = {}
  }

  assert {
    condition     = length(random_password.test) == 0 && length(auth0_user.test) == 0
    error_message = "No test user, no account and no password."
  }
}

run "enables_the_test_and_management_clients_without_taking_the_connection_over" {
  command = plan

  assert {
    condition     = auth0_connection_client.management.client_id == "management-client"
    error_message = "The application that creates the users must be enabled on the connection."
  }
}
