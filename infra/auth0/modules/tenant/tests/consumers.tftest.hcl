# Offline: the provider is mocked, so nothing here needs a tenant or credentials.
mock_provider "auth0" {}

run "lets_applications_in_only_with_a_grant" {
  command = plan

  assert {
    condition     = one(one(auth0_resource_server.members.subject_type_authorization).client).policy == "require_client_grant"
    error_message = "An application must hold a grant of its own to call the API."
  }
  assert {
    condition     = length(auth0_client.consumer) == 0 && length(auth0_client_grant.consumer) == 0
    error_message = "No application is let in unless it is listed."
  }
}

run "grants_each_consumer_what_it_lists" {
  command = plan

  variables {
    consumers = {
      reports = {
        description = "Reads the directory.", permissions = ["schools.read"]
        school      = "3f0c1b9e-8d4a-4c6e-9b2f-5a7d1e0c4b21"
      }
    }
  }

  assert {
    condition     = auth0_client.consumer["reports"].app_type == "non_interactive"
    error_message = "A consumer logs in with its own secret, never with a person."
  }
  assert {
    condition     = toset(auth0_client_grant.consumer["reports"].scopes) == toset(["schools.read"])
    error_message = "A consumer holds what it lists and no more."
  }
  assert {
    condition     = auth0_client_grant.consumer["reports"].subject_type == "client"
    error_message = "The grant is for the application itself."
  }
  assert {
    condition     = auth0_client.consumer["reports"].client_metadata.school == "3f0c1b9e-8d4a-4c6e-9b2f-5a7d1e0c4b21"
    error_message = "A consumer's tokens would not say which school it reads, and the API would show it none."
  }
}

run "keeps_families_and_changes_from_consumers" {
  command = plan

  variables {
    consumers = {
      reports = {
        description = "Asks for too much.", permissions = ["kids.read"]
        school      = "3f0c1b9e-8d4a-4c6e-9b2f-5a7d1e0c4b21"
      }
    }
  }

  expect_failures = [auth0_client_grant.consumer]
}

run "tells_the_api_which_school_an_application_reads" {
  command = plan

  assert {
    condition = (
      auth0_trigger_actions.credentials_exchange.trigger == "credentials-exchange"
      && strcontains(auth0_action.school.code, "https://lyra.edu/")
      && one(auth0_action.school.supported_triggers).id == "credentials-exchange"
    )
    error_message = "No Action runs when an application asks for a token."
  }
}

run "refuses_a_consumer_of_no_school" {
  command = plan

  variables {
    consumers = { reports = { description = "Names no school.", permissions = ["schools.read"], school = "" } }
  }

  expect_failures = [var.consumers]
}
