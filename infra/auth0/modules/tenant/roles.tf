resource "auth0_role" "this" {
  for_each = local.access_model.roles

  name        = each.key
  description = each.value.description
}

resource "auth0_role_permissions" "this" {
  for_each = local.access_model.roles

  role_id = auth0_role.this[each.key].id

  dynamic "permissions" {
    for_each = toset(each.value.permissions)
    content {
      name                       = permissions.value
      resource_server_identifier = auth0_resource_server.members.identifier
    }
  }

  depends_on = [auth0_resource_server_scopes.members]
}
