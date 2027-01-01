# Floci knows the address that a login comes from, and not its VPC: here every address that is not private is refused.
# And its certificate does not cover the database's name inside the network, so here the database has its public one,
# which leads to the emulator from there too.
locals {
  database_outsiders = { NotIpAddress = { "aws:SourceIp" = ["10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16"] } }
  database_host      = aws_cloudformation_stack.database.outputs["Endpoint"]
}

# The image of migrations.tf from Docker Hub, as the emulator and its databases: outside AWS, ECR Public limits what an
# address downloads, and GitHub's runners share theirs. An override replaces all blocks of a kind, so the rest of
# "environment" is repeated from migrations.tf.
resource "aws_codebuild_project" "migrations" {
  environment {
    type         = "LINUX_CONTAINER"
    compute_type = "BUILD_GENERAL1_SMALL"
    image        = replace(local.migrations_image, "public.ecr.aws/docker/library/", "")

    environment_variable {
      name  = "FLYWAY_URL"
      value = local.database_url
    }

    environment_variable {
      name  = "FLYWAY_USER"
      value = "admin"
    }

    environment_variable {
      name  = local.database_ca_variable
      value = local.database_ca
    }
  }
}

# A commit under test has no release, so no package and no attestation: its files come from the archive of the commit.
# The history check and the migration stay as they are.
locals {
  fetch_migrations = <<-EOT
    curl -fsSL "https://github.com/lyra-oss/members-api/archive/$COMMIT.tar.gz" | tar xz --strip-components=1
  EOT
}
