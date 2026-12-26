# Floci hands a build the name of a secret where CodeBuild hands it the value (SECRETS_MANAGER), so here Terraform reads
# the login of the database's owner. Only for an emulator: on AWS this would write the password down in the state.
# An override replaces all blocks of a kind, so the rest of "environment" is repeated from migrations.tf.
resource "aws_codebuild_project" "migrations" {
  environment {
    type         = "LINUX_CONTAINER"
    compute_type = "BUILD_GENERAL1_SMALL"
    # The image of migrations.tf from Docker Hub, as the emulator and its database: outside AWS, ECR Public limits what
    # an address downloads, and GitHub's runners share theirs.
    image = "maven:3-eclipse-temurin-25"

    environment_variable {
      name  = "FLYWAY_URL"
      value = local.database_url
    }

    environment_variable {
      name  = "FLYWAY_USER"
      value = local.owner.username
    }

    environment_variable {
      name  = "FLYWAY_PASSWORD"
      value = local.owner.password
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
