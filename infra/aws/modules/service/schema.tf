# Brings the database to the schema of this version's commit before its function changes.
action "aws_codebuild_start_build" "migrations" {
  config {
    project_name = var.migrations_project

    environment_variables_override {
      name  = "COMMIT"
      value = var.commit
      type  = "PLAINTEXT"
    }

    # Which release the commit is: its migration package is verified against both.
    environment_variables_override {
      name  = "VERSION"
      value = var.release
      type  = "PLAINTEXT"
    }
  }
}

# The commit the database was last migrated to for this version. The migrations run before it is recorded: if they fail,
# Terraform stops here, the function stays as it was, and the next run tries again.
resource "terraform_data" "schema" {
  input = var.commit

  lifecycle {
    action_trigger {
      events  = [before_create, before_update]
      actions = [action.aws_codebuild_start_build.migrations]
    }
  }
}
