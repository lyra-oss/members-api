component "tenant" {
  source = "./modules/tenant"

  providers = {
    auth0 = provider.auth0.this
  }
}
