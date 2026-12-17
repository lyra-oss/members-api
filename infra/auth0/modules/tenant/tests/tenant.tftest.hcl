# Offline: the provider is mocked, so nothing here needs a tenant or credentials.
mock_provider "auth0" {}

variables {
  access_model = {
    permissions = jsondecode(file("../../../../security/permissions.json"))
    roles       = yamldecode(file("../../access-model.yaml")).roles
  }
  management_client_id = "management-client"
  test_user_passwords  = { "parent@example.com" = "Not-a-real-password-1" }
  test_users = {
    "parent@example.com" = { given_name = "Test", family_name = "Parent", role = "parent" }
  }
}

run "grants_permissions_through_roles" {
  command = plan

  assert {
    condition     = auth0_resource_server.members.enforce_policies
    error_message = "RBAC must stay on, or tokens carry no permissions."
  }
  assert {
    condition     = length(auth0_resource_server_scopes.members.scopes) == length(var.access_model.permissions)
    error_message = "Every permission of the access model must exist in the API."
  }
  assert {
    condition = length(setsubtract(
      toset([for p in auth0_role_permissions.this["parent"].permissions : p.name]),
      toset([for p in auth0_role_permissions.this["admin"].permissions : p.name]),
    )) == 0
    error_message = "An administrator must hold every permission a parent holds."
  }
  assert {
    condition = alltrue([
      for role in ["parent", "teacher"] : length(setintersection(
        toset([for p in auth0_role_permissions.this[role].permissions : p.name]),
        toset(["adults.read", "adults.update", "schools.create", "schools.update", "schools.delete"]),
      )) == 0
    ])
    error_message = "Administration permissions belong to administrators only."
  }
}

run "keeps_sign_up_closed" {
  command = plan

  assert {
    condition     = auth0_connection.users.options[0].disable_signup
    error_message = "People must not be able to register themselves."
  }
}

run "refuses_test_users_without_a_password" {
  command = plan

  variables {
    test_user_passwords = {}
  }

  expect_failures = [var.test_user_passwords]
}
