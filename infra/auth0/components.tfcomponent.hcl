component "tenant" {
  source = "./modules/tenant"

  inputs = {
    consumers = var.consumers
  }

  providers = {
    auth0 = provider.auth0.this
  }
}
