# Offline: the provider is mocked, so nothing here needs a tenant or credentials.
mock_provider "auth0" {}

run "grants_permissions_through_roles" {
  command = plan

  assert {
    condition     = auth0_resource_server.members.enforce_policies
    error_message = "RBAC must stay on, or tokens carry no permissions."
  }
  assert {
    condition     = length(auth0_resource_server_scopes.members.scopes) == length(jsondecode(file("../../../../security/permissions.json")))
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

run "grants_only_declared_permissions" {
  command = plan

  assert {
    condition = alltrue([
      for role in auth0_role_permissions.this : alltrue([
        for p in role.permissions : contains([for s in auth0_resource_server_scopes.members.scopes : s.name], p.name)
      ])
    ])
    error_message = "A role may only hold permissions the API declares."
  }
}

run "keeps_sign_up_closed" {
  command = plan

  assert {
    condition     = auth0_connection.users.options[0].disable_signup
    error_message = "People must not be able to register themselves."
  }
}
