# The tenant the provider is configured for, so that the issuer and token URL come from it and not from a variable.
data "auth0_tenant" "current" {}
