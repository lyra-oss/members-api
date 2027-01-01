# Offline, as database.tftest.hcl. That the migrations run before the function changes shows in the integration tests.
mock_provider "aws" {
  source = "./tests/aws"
}

run "has_no_password" {
  assert {
    condition = {
      for variable in aws_codebuild_project.migrations.environment[0].environment_variable :
      variable.name => variable.value if variable.name != "FLYWAY_URL"
    } == { FLYWAY_USER = "admin", DATABASE_CA_CERTIFICATE = file("amazon-root-ca-1.pem") }
    error_message = "The driver signs each login: there is no password to hold."
  }
}

run "runs_an_image_pinned_by_its_digest" {
  assert {
    condition = length(regexall(
      "^public\\.ecr\\.aws/docker/library/maven@sha256:[0-9a-f]{64}$",
    aws_codebuild_project.migrations.environment[0].image)) == 1
    error_message = "A tag can be moved: the migrations run with rights on the database."
  }
}

run "migrates_one_at_a_time" {
  assert {
    condition     = aws_codebuild_project.migrations.concurrent_build_limit == 1
    error_message = "The database takes no lock: two builds could migrate it at once."
  }
}

run "sends_the_migrations_to_the_database_of_the_functions" {
  assert {
    condition = one([
      for variable in aws_codebuild_project.migrations.environment[0].environment_variable :
      variable.value if variable.name == "FLYWAY_URL"
    ]) == output.database.url
    error_message = "The migrations have to verify the certificate of the database too."
  }
}

run "lets_the_migrations_own_this_database_only" {
  assert {
    condition = [
      for statement in jsondecode(aws_iam_role_policy.migrations.policy).Statement : statement.Resource
      if length(regexall("dsql|secretsmanager", jsonencode(statement.Action))) > 0
    ] == [output.database.arn]
    error_message = "The migrations need this database, and no other one or secret."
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
