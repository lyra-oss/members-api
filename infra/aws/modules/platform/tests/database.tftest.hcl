# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {
  source = "./tests/aws"
}

run "names_only_the_application_as_who_a_function_logs_in_as" {
  assert {
    condition = (
      tolist(output.database.connect_arns)
      == tolist(["arn:aws:rds-db:eu-west-1:123456789012:dbuser:db-ABCDEFGHIJKL01234/members_api"])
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

run "logs_slow_statements" {
  assert {
    condition     = aws_db_instance.this.parameter_group_name == aws_db_parameter_group.this.name
    error_message = "The database would log with the defaults: no slow statement, and the values that it refuses."
  }
  # Each of the last three keeps values out of the log, some of them twice (DatabaseLogPrivacyTest).
  assert {
    condition = { for setting in aws_db_parameter_group.this.parameter : setting.name => setting.value } == {
      log_min_duration_statement        = "500"
      log_parameter_max_length          = "0"
      log_parameter_max_length_on_error = "0"
      log_error_verbosity               = "terse"
      "rds.force_ssl"                   = "1"
    }
    error_message = "The log would miss slow statements or hold personal data, or a connection go unencrypted."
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

run "has_no_replica_unless_asked" {
  assert {
    condition     = length(aws_db_instance.reader) == 0 && output.database.reader_url == null
    error_message = "A replica would cost money and replace the cache without anyone asking for it."
  }
}

run "adds_a_replica_as_closed_as_the_database" {
  variables {
    database_reader = true
  }

  assert {
    condition = (
      aws_db_instance.reader[0].replicate_source_db == aws_db_instance.this.identifier
      && !aws_db_instance.reader[0].publicly_accessible && aws_db_instance.reader[0].storage_encrypted
      && aws_db_instance.reader[0].vpc_security_group_ids == toset([aws_security_group.database.id])
      && aws_db_instance.reader[0].parameter_group_name == aws_db_parameter_group.this.name
      && aws_db_instance.reader[0].ca_cert_identifier == "rds-ca-rsa2048-g1"
      && aws_db_instance.reader[0].backup_retention_period == 7
    )
    error_message = "The replica would hold the same data with less protection, or log what the database does not."
  }
  assert {
    condition = (
      strcontains(output.database.reader_url, "?sslmode=verify-full&")
      && length(output.database.connect_arns) == 2
    )
    error_message = "The application would not check the replica's certificate, or could not log in to it."
  }
}
