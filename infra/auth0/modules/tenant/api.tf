# The Members API: RBAC puts the user's permissions, taken from their roles, into every access token.
resource "auth0_resource_server" "members" {
  name                   = "Lyra Members API"
  identifier             = var.api_identifier
  signing_alg            = "RS256"
  enforce_policies       = true
  token_dialect          = "rfc9068_profile_authz"
  token_lifetime         = var.token_lifetime
  token_lifetime_for_web = min(var.token_lifetime, 7200)
  allow_offline_access   = false

  # Users reach the API through their roles. An application calls it on its own behalf only with a grant of its own
  # (consumers.tf).
  subject_type_authorization {
    user {
      policy = "allow_all"
    }
    client {
      policy = "require_client_grant"
    }
  }
}

resource "auth0_resource_server_scopes" "members" {
  resource_server_identifier = auth0_resource_server.members.identifier

  dynamic "scopes" {
    for_each = local.access_model.permissions
    content {
      name        = scopes.key
      description = scopes.value
    }
  }
}
