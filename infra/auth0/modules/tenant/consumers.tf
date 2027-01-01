# The applications that call the API on their own behalf: one each, with its own secret, so that each can be granted,
# followed in the logs and cut off alone. Their secrets are read in the Auth0 dashboard, never from Terraform.
resource "auth0_client" "consumer" {
  for_each = var.consumers

  name            = each.key
  description     = each.value.description
  app_type        = "non_interactive"
  grant_types     = ["client_credentials"]
  oidc_conformant = true

  # The one school it reads: the Action puts it in its tokens (action.tf).
  client_metadata = {
    school = each.value.school
  }

  jwt_configuration {
    alg = "RS256"
  }
}

resource "auth0_client_grant" "consumer" {
  for_each = var.consumers

  client_id    = auth0_client.consumer[each.key].client_id
  audience     = auth0_resource_server.members.identifier
  scopes       = sort(each.value.permissions)
  subject_type = "client"

  lifecycle {
    precondition {
      condition     = length(setsubtract(each.value.permissions, local.access_model.consumers.permissions)) == 0
      error_message = "The consumer ${each.key} asks for a permission that access-model.yaml keeps from consumers."
    }
  }

  depends_on = [auth0_resource_server_scopes.members]
}
