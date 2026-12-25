# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {
  source = "../modules/platform/tests/aws"
}

variables {
  image_repository = "123456789012.dkr.ecr.eu-west-1.amazonaws.com/members-api"
  services         = {}
}

run "staging_trusts_the_development_tenant" {
  variables {
    environment = "staging"
  }

  assert {
    condition     = local.issuer == "https://dev-ukjpr4q6tsnlrp5h.us.auth0.com/"
    error_message = "Staging would refuse the tokens of its tests."
  }
}

run "production_trusts_the_tenant_its_workspace_names" {
  variables {
    environment = "production"
    issuer      = "https://members.eu.auth0.com/"
  }

  assert {
    condition     = local.issuer == "https://members.eu.auth0.com/"
    error_message = "Production would trust another tenant."
  }
}

run "production_does_not_start_without_its_tenant" {
  command = plan

  variables {
    environment = "production"
  }

  expect_failures = [var.issuer]
}

run "production_never_trusts_the_development_tenant" {
  command = plan

  variables {
    environment = "production"
    issuer      = "https://dev-ukjpr4q6tsnlrp5h.us.auth0.com/"
  }

  expect_failures = [var.issuer]
}
