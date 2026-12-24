# Offline, as api.tftest.hcl. That the migrations run before the function changes shows in the integration tests.
mock_provider "aws" {
  source = "./tests/aws"
}

variables {
  image_uri = "123456789012.dkr.ecr.eu-west-1.amazonaws.com/members-api:1"
  commit    = "0123456789abcdef0123456789abcdef01234567"
}

run "never_writes_the_password_down" {
  assert {
    condition = {
      for variable in aws_codebuild_project.migrations.environment[0].environment_variable :
      variable.name => "${variable.type} ${variable.value}" if variable.name != "FLYWAY_URL"
      } == {
      FLYWAY_USER     = "SECRETS_MANAGER arn:aws:secretsmanager:eu-west-1:123456789012:secret:owner:username"
      FLYWAY_PASSWORD = "SECRETS_MANAGER arn:aws:secretsmanager:eu-west-1:123456789012:secret:owner:password"
    }
    error_message = "The login of the owner has to stay in Secrets Manager."
  }
}

run "lets_the_migrations_read_no_other_secret" {
  assert {
    condition = [
      for statement in jsondecode(aws_iam_role_policy.migrations.policy).Statement : statement.Resource
      if length(regexall("secretsmanager", jsonencode(statement.Action))) > 0
    ] == ["arn:aws:secretsmanager:eu-west-1:123456789012:secret:owner"]
    error_message = "The migrations need the login of the database's owner, and nothing else."
  }
}

run "lets_the_migrations_only_look_beyond_what_is_theirs" {
  assert {
    condition = alltrue([
      for statement in jsondecode(aws_iam_role_policy.migrations.policy).Statement :
      alltrue([for action in flatten([statement.Action]) : startswith(action, "ec2:Describe")])
      if statement.Resource == "*"
    ])
    error_message = "The migrations can change something that belongs to another application."
  }
}

run "refuses_what_can_change_its_meaning" {
  command = plan

  variables {
    commit = "main"
  }

  expect_failures = [var.commit]
}
