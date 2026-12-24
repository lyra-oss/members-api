# Offline, as api.tftest.hcl.
mock_provider "aws" {
  source = "./tests/aws"
}

variables {
  image_uri = "123456789012.dkr.ecr.eu-west-1.amazonaws.com/members-api:1"
  commit    = "0123456789abcdef0123456789abcdef01234567"
}

run "lets_the_function_log_in_as_the_application_only" {
  assert {
    condition = jsondecode(aws_iam_role_policy.database.policy).Statement == [{
      Effect   = "Allow"
      Action   = "rds-db:connect"
      Resource = "arn:aws:rds-db:eu-west-1:123456789012:dbuser:db-ABCDEFGHIJKL01234/members_api"
    }]
    error_message = "The function could log in as another user, such as the owner, or to another database."
  }
}

run "keeps_the_database_out_of_reach" {
  assert {
    condition     = !aws_db_instance.this.publicly_accessible
    error_message = "The database has an address on the internet."
  }
  assert {
    condition     = aws_db_instance.this.vpc_security_group_ids == toset([aws_security_group.database.id])
    error_message = "Another security group could open the database."
  }
  assert {
    condition = (
      aws_vpc_security_group_ingress_rule.database_from_function.referenced_security_group_id
      == aws_security_group.function.id
      && aws_vpc_security_group_ingress_rule.database_from_migrations.referenced_security_group_id
      == aws_security_group.migrations.id
    )
    error_message = "Something other than the function and the migrations reaches the database."
  }
}

run "keeps_the_data_of_a_database_that_is_deleted" {
  assert {
    condition = (
      aws_db_instance.this.deletion_protection && !aws_db_instance.this.skip_final_snapshot
      && aws_db_instance.this.final_snapshot_identifier == "members-api-final"
    )
    error_message = "Deleting the database would lose its data."
  }
}

run "lets_a_test_delete_its_database" {
  variables {
    database_deletion_protection = false
  }

  assert {
    condition     = !aws_db_instance.this.deletion_protection && aws_db_instance.this.skip_final_snapshot
    error_message = "A test could not remove what it creates."
  }
}
