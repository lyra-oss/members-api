# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {
  source = "./tests/aws"
}

run "names_only_the_application_as_who_a_function_logs_in_as" {
  assert {
    condition = (
      output.database.connect_arn
      == "arn:aws:rds-db:eu-west-1:123456789012:dbuser:db-ABCDEFGHIJKL01234/members_api"
    )
    error_message = "A function could log in as another user, such as the owner, or to another database."
  }
}

run "lets_nobody_pass_for_the_database" {
  assert {
    condition     = strcontains(output.database.url, "?sslmode=verify-full&")
    error_message = "The application would not look at the certificate of the server."
  }
  assert {
    condition = endswith(
      output.database.url,
      "SingleCertValidatingFactory&sslfactoryarg=${urlencode(file("rds-ca-rsa2048-g1-eu-west-1.pem"))}"
    )
    error_message = "The application would trust another CA."
  }
  assert {
    condition     = aws_db_instance.this.ca_cert_identifier == "rds-ca-rsa2048-g1"
    error_message = "The certificate of the database would come from a CA that the application does not trust."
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
    condition = {
      for name, rule in aws_vpc_security_group_ingress_rule.database : name => rule.referenced_security_group_id
      } == {
      function   = aws_security_group.client["function"].id
      migrations = aws_security_group.client["migrations"].id
    }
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
