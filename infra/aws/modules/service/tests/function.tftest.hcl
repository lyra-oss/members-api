# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {
  source = "./tests/aws"
}

variables {
  major              = "v0"
  release            = "0.1.0-RC1"
  image_uri          = "123456789012.dkr.ecr.eu-west-1.amazonaws.com/members-api:1"
  commit             = "0123456789abcdef0123456789abcdef01234567"
  migrations_project = "members-api-migrations"
  network            = { subnet_ids = ["subnet-1"], security_group_id = "sg-1" }
  gateway            = { id = "api", execution_arn = "arn:aws:execute-api:eu-west-1:123456789012:api" }
  database = {
    url          = "jdbc:postgresql://database:5432/members?sslmode=verify-full"
    user         = "members_api"
    connect_arns = ["arn:aws:rds-db:eu-west-1:123456789012:dbuser:db-ABCDEFGHIJKL01234/members_api"]
  }
  cache = {
    url  = "rediss://cache:6379"
    name = "members-api"
    user = "members-api"
    connect_arns = [
      "arn:aws:elasticache:eu-west-1:123456789012:replicationgroup:members-api",
      "arn:aws:elasticache:eu-west-1:123456789012:user:members-api"
    ]
  }
}

run "keeps_what_lambda_needs_next_to_what_the_deployment_sets" {
  variables {
    environment = { SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI = "https://issuer.example/" }
  }

  assert {
    condition = nonsensitive(aws_lambda_function.api.environment[0].variables) == tomap({
      SPRING_DATASOURCE_URL                                = var.database.url
      SPRING_DATASOURCE_USERNAME                           = "members_api"
      MEMBERS_CACHE_ENABLED                                = "true"
      MEMBERS_CACHE_ADDRESS                                = "rediss://cache:6379"
      MEMBERS_CACHE_NAME                                   = "members-api"
      MEMBERS_CACHE_USER                                   = "members-api"
      SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI = "https://issuer.example/"
      AWS_LWA_ENABLE_COMPRESSION                           = "true"
    })
    error_message = "The function needs both its own settings and the deployment's."
  }
}

run "lets_the_deployment_change_a_setting" {
  variables {
    environment = { SPRING_DATASOURCE_USERNAME = "other" }
  }

  assert {
    condition = (
      nonsensitive(aws_lambda_function.api.environment[0].variables)["SPRING_DATASOURCE_USERNAME"] == "other"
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

run "gives_each_version_its_own_function_and_path" {
  variables {
    major   = "v1"
    release = "1.0.0"
  }

  assert {
    condition = (
      aws_lambda_function.api.function_name == "members-api-v1" && aws_iam_role.api.name == "members-api-v1"
      && keys(aws_apigatewayv2_route.version) == ["ANY /v1", "ANY /v1/{proxy+}"]
    )
    error_message = "Two live versions would take each other's place, or the entry point of one would not answer."
  }
}

run "lets_the_function_log_in_as_the_application_only" {
  assert {
    condition = aws_iam_role_policy.database.policy == jsonencode({
      Version = "2012-10-17"
      Statement = [{
        Effect   = "Allow"
        Action   = "rds-db:connect"
        Resource = var.database.connect_arns
      }]
    })
    error_message = "The function could log in as another user, such as the owner, or to another database."
  }
}

run "lets_the_function_log_in_to_the_cache_and_to_nothing_else_of_it" {
  assert {
    condition = aws_iam_role_policy.cache.policy == jsonencode({
      Version = "2012-10-17"
      Statement = [{
        Effect   = "Allow"
        Action   = "elasticache:Connect"
        Resource = var.cache.connect_arns
      }]
    })
    error_message = "The function could not log in to the cache, or could do more than that."
  }
}

run "refuses_what_can_change_its_meaning" {
  command = plan

  variables {
    commit = "main"
  }

  expect_failures = [var.commit]
}

run "refuses_a_release_of_another_major_version" {
  command = plan

  variables {
    release = "1.0.0"
  }

  expect_failures = [var.release]
}

run "refuses_what_is_no_release" {
  command = plan

  variables {
    release = "0.1.0-SNAPSHOT"
  }

  expect_failures = [var.release]
}

run "records_what_runs" {
  assert {
    condition     = output.running.release == "0.1.0-RC1" && output.running.commit == var.commit
    error_message = "A deployment would not know what runs."
  }
}

run "reads_from_a_replica_without_the_cache" {
  variables {
    database = {
      url          = "jdbc:postgresql://database:5432/members?sslmode=verify-full"
      reader_url   = "jdbc:postgresql://reader:5432/members?sslmode=verify-full"
      user         = "members_api"
      connect_arns = ["arn:aws:rds-db:eu-west-1:123456789012:dbuser:db-ABCDEFGHIJKL01234/members_api"]
    }
  }

  assert {
    condition = (
      nonsensitive(aws_lambda_function.api.environment[0].variables)["MEMBERS_DATABASE_READER_URL"]
      == var.database.reader_url
      && nonsensitive(aws_lambda_function.api.environment[0].variables)["MEMBERS_CACHE_ENABLED"] == "false"
    )
    error_message = "The application would not start with both, or would not use the replica."
  }
}
