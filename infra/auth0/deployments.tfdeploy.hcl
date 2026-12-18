# The secret of the Management API application lives in the variable set of the same name: it never leaves HCP.
store "varset" "auth0_dev" {
  name     = "auth0-dev"
  category = "env"
}

# One deployment per tenant: everything else is the same for all of them. Add a tenant by adding a deployment (and its
# variable set). The test users are not part of it: see infra/auth0/test-users.
deployment "dev" {
  inputs = {
    auth0_domain        = "dev-ukjpr4q6tsnlrp5h.us.auth0.com"
    auth0_client_id     = "L0GdkxTFKysEdqabh8BtMWoHdJxnbT61"
    auth0_client_secret = store.varset.auth0_dev.AUTH0_CLIENT_SECRET
  }
}
