# Brings the database to the schema of a release before the function changes. Only something inside the network reaches
# the database, so CodeBuild runs the migrations there.
resource "aws_codebuild_project" "migrations" {
  name          = local.migrations_name
  description   = "Migrates the database"
  service_role  = aws_iam_role.migrations.arn
  build_timeout = 30

  artifacts {
    type = "NO_ARTIFACTS"
  }

  environment {
    type         = "LINUX_CONTAINER"
    compute_type = "BUILD_GENERAL1_SMALL"
    # A JDK with curl. Amazon's copy of the official image: Docker Hub limits how often CodeBuild may download one.
    image = "public.ecr.aws/docker/library/maven:3-eclipse-temurin-25"

    environment_variable {
      name  = "FLYWAY_URL"
      value = local.database_url
    }

    # The owner of the tables. CodeBuild reads the login when a build starts, and hides it in the log.
    environment_variable {
      name  = "FLYWAY_USER"
      type  = "SECRETS_MANAGER"
      value = "${local.owner_secret_arn}:username"
    }

    environment_variable {
      name  = "FLYWAY_PASSWORD"
      type  = "SECRETS_MANAGER"
      value = "${local.owner_secret_arn}:password"
    }
  }

  source {
    type      = "NO_SOURCE"
    buildspec = file("${path.module}/migrations.buildspec.yml")
  }

  vpc_config {
    vpc_id             = aws_vpc.this.id
    subnets            = [for subnet in aws_subnet.private : subnet.id]
    security_group_ids = [aws_security_group.migrations.id]
  }

  logs_config {
    cloudwatch_logs {
      group_name = aws_cloudwatch_log_group.migrations.name
    }
  }
}

action "aws_codebuild_start_build" "migrations" {
  config {
    project_name = aws_codebuild_project.migrations.name

    environment_variables_override {
      name  = "COMMIT"
      value = var.commit
      type  = "PLAINTEXT"
    }
  }
}

# The commit the database was last migrated to. The migrations run before it is recorded: if they fail, Terraform stops
# here, the function stays as it was, and the next run tries again.
resource "terraform_data" "schema" {
  input = var.commit

  lifecycle {
    action_trigger {
      events  = [before_create, before_update]
      actions = [action.aws_codebuild_start_build.migrations]
    }
  }

  # What a build needs to reach the source, the secret and the database.
  depends_on = [
    aws_iam_role_policy.migrations,
    aws_route_table_association.private,
    aws_route_table_association.public,
    aws_vpc_security_group_egress_rule.migrations_to_https,
    aws_vpc_security_group_egress_rule.migrations_to_database,
    aws_vpc_security_group_ingress_rule.database_from_migrations,
  ]
}
