resource "auth0_action" "claims" {
  name    = "lyra-access-token-claims"
  runtime = "node22"
  deploy  = true
  code    = file("${path.module}/actions/post-login.js")

  supported_triggers {
    id      = "post-login"
    version = "v3"
  }
}

resource "auth0_trigger_actions" "post_login" {
  trigger = "post-login"

  actions {
    id           = auth0_action.claims.id
    display_name = auth0_action.claims.name
  }
}
