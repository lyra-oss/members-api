locals {
  # compose.yml pins the official image.
  pinned_image = yamldecode(file("${path.module}/compose.yml")).services.migrations.image
  # Amazon's copy of it. CodeBuild takes an image by its tag or by its digest: here without the tag.
  migrations_image = "public.ecr.aws/docker/library/${replace(local.pinned_image, "/:[^:@/]+@/", "@")}"
}

# Brings the database to the schema of a release. Each live version starts it before its function changes
# (modules/service). Only something inside the network reaches the database, so CodeBuild runs the migrations there.
resource "aws_codebuild_project" "migrations" {
  name          = local.migrations_name
  description   = "Migrates the database"
  service_role  = aws_iam_role.migrations.arn
  build_timeout = 30
  # Aurora DSQL takes no lock that makes Flyway wait: a second build is refused while one runs.
  concurrent_build_limit = 1

  artifacts {
    type = "NO_ARTIFACTS"
  }

  environment {
    type         = "LINUX_CONTAINER"
    compute_type = "BUILD_GENERAL1_SMALL"
    # A JDK with curl.
    image = local.migrations_image

    environment_variable {
      name  = "FLYWAY_URL"
      value = local.database_url
    }

    # The owner of the tables. The driver signs the login with the build's role, so there is no password.
    environment_variable {
      name  = "FLYWAY_USER"
      value = "admin"
    }

    # The URL names it.
    environment_variable {
      name  = local.database_ca_variable
      value = local.database_ca
    }
  }

  source {
    type      = "NO_SOURCE"
    buildspec = templatefile("${path.module}/migrations.buildspec.yml", { fetch = local.fetch_migrations })
  }

  vpc_config {
    vpc_id             = aws_vpc.this.id
    subnets            = [for subnet in aws_subnet.private : subnet.id]
    security_group_ids = [aws_security_group.client["migrations"].id]
  }

  logs_config {
    cloudwatch_logs {
      group_name = aws_cloudwatch_log_group.migrations.name
    }
  }
}
