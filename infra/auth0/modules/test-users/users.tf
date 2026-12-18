# What the tenant module provisions, found by name: the connection and the roles are the tenant's, not ours.
data "auth0_connection" "users" {
  name = var.connection_name
}

data "auth0_role" "this" {
  for_each = toset([for user in var.test_users : user.role])

  name = each.key
}

resource "auth0_user" "test" {
  for_each = var.test_users

  connection_name = data.auth0_connection.users.name
  email           = each.key
  email_verified  = true
  given_name      = each.value.given_name
  family_name     = each.value.family_name
  name            = "${each.value.given_name} ${each.value.family_name}"
  password        = random_password.test[each.key].result
  app_metadata    = jsonencode({ lyra_id = uuidv5("url", "mailto:${each.key}") })

  # Auth0 only lets an application create users in a connection it is enabled on.
  depends_on = [auth0_connection_client.management]
}

resource "auth0_user_roles" "test" {
  for_each = var.test_users

  user_id = auth0_user.test[each.key].id
  roles   = [data.auth0_role.this[each.value.role].id]
}
