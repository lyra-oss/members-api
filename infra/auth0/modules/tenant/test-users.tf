resource "auth0_user" "test" {
  for_each = var.test_users

  connection_name     = auth0_connection.users.name
  email               = each.key
  email_verified      = true
  given_name          = each.value.given_name
  family_name         = each.value.family_name
  name                = "${each.value.given_name} ${each.value.family_name}"
  password_wo         = var.test_user_password
  password_wo_version = var.test_user_password_version
  app_metadata        = jsonencode({ lyra_id = uuidv5("url", "mailto:${each.key}") })

  depends_on = [auth0_connection_clients.users]
}

resource "auth0_user_roles" "test" {
  for_each = var.test_users

  user_id = auth0_user.test[each.key].id
  roles   = [auth0_role.this[each.value.role].id]
}
