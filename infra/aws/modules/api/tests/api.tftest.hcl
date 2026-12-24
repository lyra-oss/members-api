# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {
  source = "./tests/aws"
}

variables {
  image_uri = "123456789012.dkr.ecr.eu-west-1.amazonaws.com/members-api:1"
  commit    = "0123456789abcdef0123456789abcdef01234567"
}

run "keeps_what_lambda_needs_next_to_what_the_deployment_sets" {
  variables {
    environment = { SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI = "https://issuer.example/" }
  }

  assert {
    condition = nonsensitive(aws_lambda_function.api.environment[0].variables) == tomap({
      LOGGING_STRUCTURED_FORMAT_CONSOLE          = "ecs"
      MANAGEMENT_OTLP_METRICS_EXPORT_ENABLED     = "false"
      SERVER_FORWARD_HEADERS_STRATEGY            = "native"
      SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE = "2"
      SPRING_DATASOURCE_URL = join("", [
        "jdbc:postgresql://members-api.abcdefghijkl.eu-west-1.rds.amazonaws.com:5432/members", "?sslmode=require"
      ])
      SPRING_DATASOURCE_USERNAME                           = "members_api"
      SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI = "https://issuer.example/"
    })
    error_message = "The function needs both its own settings and the deployment's."
  }
}

run "lets_the_deployment_change_a_setting" {
  variables {
    environment = { SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE = "1" }
  }

  assert {
    condition = (
      nonsensitive(aws_lambda_function.api.environment[0].variables)["SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE"] == "1"
    )
    error_message = "The deployment's value wins."
  }
}

run "lets_only_this_api_call_the_function" {
  assert {
    condition     = aws_lambda_permission.gateway.source_arn == "arn:aws:execute-api:eu-west-1:123456789012:api/*"
    error_message = "Any other API of any account could call the function."
  }
}
