# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {
  source = "./tests/aws"
}

run "lets_the_function_log_in_without_a_password" {
  assert {
    condition = (
      output.database.user == "members_api"
      && output.database.arn == "arn:aws:dsql:eu-west-1:123456789012:cluster/abcdefghijklmnopqrstuvwxyz"
      && output.database.driver == "software.amazon.dsql.jdbc.DSQLConnector"
      && output.database.dialect == "software.amazon.dsql.hibernate.dialect.AuroraDSQLDialect"
    )
    error_message = "The application would log in as the owner, or not speak to this database."
  }
}

run "lets_nobody_pass_for_the_database" {
  assert {
    condition = startswith(output.database.url, join("", [
      "jdbc:aws-dsql:postgresql://abcdefghijklmnopqrstuvwxyz.dsql-abcd.eu-west-1.on.aws:5432/postgres",
      "?region=eu-west-1&sslmode=verify-full&"
    ]))
    error_message = "The application would go outside the network, or not look at the certificate of the server."
  }
  assert {
    condition = (
      endswith(output.database.url, "SingleCertValidatingFactory&sslfactoryarg=env:DATABASE_CA_CERTIFICATE")
      && output.database.environment == tomap({ DATABASE_CA_CERTIFICATE = file("amazon-root-ca-1.pem") })
    )
    error_message = "The application would trust another CA."
  }
}

run "keeps_the_database_out_of_reach" {
  assert {
    condition = jsondecode(
      jsondecode(aws_cloudformation_stack.database.template_body).Resources.Database.Properties.PolicyDocument
      ).Statement == [{
        Effect    = "Deny"
        Principal = { AWS = "*" }
        Action    = ["dsql:DbConnect", "dsql:DbConnectAdmin"]
        Resource  = "*"
        Condition = { StringNotEquals = { "aws:SourceVpc" = aws_vpc.this.id } }
    }]
    error_message = "Whoever has the permissions in the account could log in from the internet."
  }
  assert {
    condition = (
      aws_vpc_endpoint.database.service_name == "com.amazonaws.eu-west-1.dsql-abcd"
      && aws_vpc_endpoint.database.vpc_endpoint_type == "Interface"
      && aws_vpc_endpoint.database.private_dns_enabled
      && aws_vpc_endpoint.database.subnet_ids == toset([for subnet in aws_subnet.private : subnet.id])
      && aws_vpc_endpoint.database.security_group_ids == toset([aws_security_group.database.id])
    )
    error_message = "The database's name would not resolve inside the network, or another group could open it."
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

run "encrypts_with_a_key_of_its_own" {
  assert {
    condition = (
      jsondecode(aws_cloudformation_stack.database.template_body).Resources.Database.Properties.KmsEncryptionKey
      == aws_kms_key.database.arn
      && aws_kms_key.database.enable_key_rotation && aws_kms_key.database.rotation_period_in_days == 90
      && aws_backup_vault.database.kms_key_arn == aws_kms_key.database.arn
    )
    error_message = "What is written to disk would not have a key of the account's own, renewed every 90 days."
  }
  assert {
    condition = [
      for statement in jsondecode(aws_kms_key.database.policy).Statement : statement.Condition
      if try(statement.Principal.Service, "") == "dsql.amazonaws.com"
    ] == [{ ArnLike = { "aws:SourceArn" = "arn:aws:dsql:eu-west-1:123456789012:cluster/*" } }]
    error_message = "The database could not use the key, or a database of another account could."
  }
}

run "keeps_the_data_of_a_database" {
  assert {
    condition = (
      jsondecode(aws_cloudformation_stack.database.template_body).Resources.Database.Properties.DeletionProtectionEnabled
      && jsondecode(aws_cloudformation_stack.database.template_body).Resources.Database.Properties.RecoveryPeriodInDays == 7
    )
    error_message = "The database could be deleted, or not be restored to a moment before a mistake."
  }
}

run "lets_a_test_delete_its_database" {
  variables {
    database_deletion_protection = false
  }

  assert {
    condition = (
      !jsondecode(aws_cloudformation_stack.database.template_body).Resources.Database.Properties.DeletionProtectionEnabled
    )
    error_message = "A test could not remove what it creates."
  }
}

run "keeps_copies_outside_the_cluster" {
  assert {
    condition = (
      aws_backup_selection.database.resources == toset([output.database.arn])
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
