# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {
  source = "./tests/aws"
}

run "names_only_the_application_as_who_a_function_logs_in_as" {
  assert {
    condition = (
      output.database.connect_arn
      == "arn:aws:rds-db:eu-west-1:123456789012:dbuser:cluster-ABCDEFGHIJKL01234/members_api"
    )
    error_message = "A function could log in as another user, such as the owner, or to another database."
  }
  assert {
    condition = (
      aws_rds_cluster.this.iam_database_authentication_enabled && aws_rds_cluster.this.manage_master_user_password
    )
    error_message = "A function could not log in without a password, or someone would have to hold the owner's."
  }
}

run "lets_nobody_pass_for_the_database" {
  assert {
    condition = startswith(
      output.database.url,
      "jdbc:postgresql://members-api.cluster-abcdefghijkl.eu-west-1.rds.amazonaws.com:5432/members?sslmode=verify-full&"
    )
    error_message = "The application would not write to the cluster, or not look at the certificate of the server."
  }
  assert {
    condition = endswith(
      output.database.url,
      "SingleCertValidatingFactory&sslfactoryarg=${urlencode(file("rds-ca-rsa2048-g1-eu-west-1.pem"))}"
    )
    error_message = "The application would trust another CA."
  }
  assert {
    condition     = alltrue([for i in aws_rds_cluster_instance.this : i.ca_cert_identifier == "rds-ca-rsa2048-g1"])
    error_message = "The certificate of the database would come from a CA that the application does not trust."
  }
}

run "keeps_the_database_out_of_reach" {
  assert {
    condition = (
      aws_rds_cluster.this.storage_encrypted
      && !anytrue([for i in aws_rds_cluster_instance.this : i.publicly_accessible])
    )
    error_message = "The database has an address on the internet, or sits on a disk in the clear."
  }
  assert {
    condition     = aws_rds_cluster.this.vpc_security_group_ids == toset([aws_security_group.database.id])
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
    condition = (
      aws_rds_cluster.this.db_cluster_parameter_group_name == aws_rds_cluster_parameter_group.this.name
      && aws_rds_cluster.this.enabled_cloudwatch_logs_exports == toset(["postgresql"])
    )
    error_message = "The database would log with the defaults, or nowhere that it can be read."
  }
  # All but the slow statements keep personal data out of the log, some of it twice (DatabaseLogPrivacyTest).
  assert {
    condition = { for setting in aws_rds_cluster_parameter_group.this.parameter : setting.name => setting.value } == {
      log_statement                     = "none"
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
      aws_rds_cluster.this.deletion_protection && !aws_rds_cluster.this.skip_final_snapshot
      && aws_rds_cluster.this.final_snapshot_identifier == "members-api-final"
    )
    error_message = "Deleting the database would lose its data."
  }
}

run "lets_a_test_delete_its_database" {
  variables {
    database_deletion_protection = false
  }

  assert {
    condition     = !aws_rds_cluster.this.deletion_protection && aws_rds_cluster.this.skip_final_snapshot
    error_message = "A test could not remove what it creates."
  }
}

run "has_one_instance_unless_asked" {
  assert {
    condition     = length(aws_rds_cluster_instance.this) == 1 && output.database.reader_url == null
    error_message = "A second instance would cost money without anyone asking for it."
  }
}

run "keeps_a_second_instance_in_another_zone" {
  variables {
    database_multi_az = true
  }

  assert {
    condition = (
      length(distinct([for i in aws_rds_cluster_instance.this : i.availability_zone])) == 2
      && output.database.reader_url == null
    )
    error_message = "Nothing in another zone would take over, or the queries would move without being asked to."
  }
}

run "sends_the_queries_to_the_other_instance" {
  variables {
    database_reader = true
  }

  assert {
    condition     = length(aws_rds_cluster_instance.this) == 2
    error_message = "There would be no instance besides the one that writes."
  }
  assert {
    condition = startswith(
      output.database.reader_url,
      "jdbc:postgresql://members-api.cluster-ro-abcdefghijkl.eu-west-1.rds.amazonaws.com:5432/members?sslmode=verify-full&"
    )
    error_message = "The queries would go to the instance that writes, or not check its certificate."
  }
}

run "encrypts_with_a_key_of_its_own" {
  assert {
    condition = (
      aws_rds_cluster.this.kms_key_id == aws_kms_key.database.arn && aws_kms_key.database.enable_key_rotation
      && aws_kms_key.database.rotation_period_in_days == 90
      && aws_backup_vault.database.kms_key_arn == aws_kms_key.database.arn
    )
    error_message = "What is written to disk would not have a key of the account's own, renewed every 90 days."
  }
}

run "changes_the_password_of_the_owner_every_day" {
  assert {
    condition = (
      aws_secretsmanager_secret_rotation.owner.secret_id == "arn:aws:secretsmanager:eu-west-1:123456789012:secret:owner"
      && one(aws_secretsmanager_secret_rotation.owner.rotation_rules).schedule_expression == "rate(1 day)"
    )
    error_message = "A password that leaked would open the database for a week."
  }
}

run "keeps_copies_outside_the_cluster" {
  assert {
    condition = (
      aws_backup_selection.database.resources == toset([aws_rds_cluster.this.arn])
      && one(aws_backup_plan.database.rule).target_vault_name == aws_backup_vault.database.name
      && one(one(aws_backup_plan.database.rule).lifecycle).delete_after == 35
    )
    error_message = "The database would have no copy that stays when the cluster is deleted."
  }
  assert {
    condition     = !aws_backup_vault.database.force_destroy
    error_message = "Deleting the vault would take the copies of a protected database with it."
  }
}
