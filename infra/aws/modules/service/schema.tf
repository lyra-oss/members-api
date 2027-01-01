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

    # Who the migration step gives the application's database user to.
    environment_variables_override {
      name  = "FUNCTION_ROLE_ARN"
      value = aws_iam_role.api.arn
      type  = "PLAINTEXT"
    }
  }
}

# What the database was last migrated for, for this version. The migrations run before it is recorded: if they fail,
# Terraform stops here, the function stays as it was, and the next run tries again. The same happens to a second
# version that needs the project while it migrates for another one.
resource "terraform_data" "schema" {
  # A new database or a new role needs the migration step as much as a new commit does.
  input = { commit = var.commit, database = var.database.arn, role = aws_iam_role.api.arn }

  lifecycle {
    action_trigger {
      events  = [before_create, before_update]
      actions = [action.aws_codebuild_start_build.migrations]
    }
  }
}
