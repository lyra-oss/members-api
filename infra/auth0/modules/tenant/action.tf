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

# An application calls with no person, so no login runs: this is its moment to say which school it reads.
resource "auth0_action" "school" {
  name    = "lyra-application-school"
  runtime = "node22"
  deploy  = true
  code    = file("${path.module}/actions/credentials-exchange.js")

  supported_triggers {
    id      = "credentials-exchange"
    version = "v2"
  }
}

resource "auth0_trigger_actions" "credentials_exchange" {
  trigger = "credentials-exchange"

  actions {
    id           = auth0_action.school.id
    display_name = auth0_action.school.name
  }
}
