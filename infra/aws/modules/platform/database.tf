locals {
  # Who the application logs in as. A migration creates it (V3), and it owns nothing.
  database_user = "members_api"
  # The function and the migrations only talk to a server whose certificate is for this name and comes from the CA of
  # the database. The driver takes the certificate of that CA from the URL, so neither of them needs a file.
  database_options = join("", [
    "sslmode=verify-full",
    "&sslfactory=org.postgresql.ssl.SingleCertValidatingFactory&sslfactoryarg=${urlencode(file(local.database_ca))}"
  ])
  database_url = join("", [
    "jdbc:postgresql://${aws_db_instance.this.endpoint}/${aws_db_instance.this.db_name}?${local.database_options}"
  ])
  # Null without a replica.
  reader_url = one([
    for reader in aws_db_instance.reader :
    "jdbc:postgresql://${reader.endpoint}/${aws_db_instance.this.db_name}?${local.database_options}"
  ])
  # From https://truststore.pki.rds.amazonaws.com. Each Region has its own, so a plan for another one stops here.
  database_ca = "${path.module}/rds-ca-rsa2048-g1-${data.aws_region.current.region}.pem"
  # Those of the log, which goes to CloudWatch, show every statement that takes long, so that one that misses an index
  # shows. Never a value: names, e-mails and birthdates, also of children, are values of statements.
  database_parameters = {
    log_min_duration_statement        = "500"   # Milliseconds. What the API asks takes a few.
    log_parameter_max_length          = "0"     # Not the values that a slow statement was run with,
    log_parameter_max_length_on_error = "0"     # nor those of one that failed.
    log_error_verbosity               = "terse" # No DETAIL, which names the value that a unique constraint refused.
  }
}

resource "aws_db_parameter_group" "this" {
  name_prefix = "${var.name}-"
  family      = "postgres18"

  # Nobody connects without encryption. Written out, where Checkov reads it.
  parameter {
    name  = "rds.force_ssl"
    value = "1"
  }

  dynamic "parameter" {
    for_each = local.database_parameters
    content {
      name  = parameter.key
      value = parameter.value
    }
  }

  lifecycle {
    create_before_destroy = true
  }
}

resource "aws_db_subnet_group" "this" {
  name       = var.name
  subnet_ids = [for subnet in aws_subnet.private : subnet.id]
}

resource "aws_db_instance" "this" {
  identifier     = var.name
  engine         = "postgres"
  engine_version = "18"
  instance_class = var.database_instance_class
  db_name        = "members"

  parameter_group_name = aws_db_parameter_group.this.name

  auto_minor_version_upgrade = true # In the maintenance window: they fix vulnerabilities.

  allocated_storage     = 20
  max_allocated_storage = 100
  storage_type          = "gp3"
  storage_encrypted     = true

  # The owner of the tables, whom only the migrations log in as. RDS makes up the password, keeps it in Secrets Manager
  # and changes it every week, so it is in no variable, state or output. The application has none: IAM vouches for it.
  username                            = "members"
  manage_master_user_password         = true
  iam_database_authentication_enabled = true

  ca_cert_identifier = "rds-ca-rsa2048-g1" # What signs the certificate of the database: database_ca.

  db_subnet_group_name   = aws_db_subnet_group.this.name
  vpc_security_group_ids = [aws_security_group.database.id]
  publicly_accessible    = false
  multi_az               = var.database_multi_az

  backup_retention_period   = 7
  copy_tags_to_snapshot     = true
  deletion_protection       = var.database_deletion_protection
  skip_final_snapshot       = !var.database_deletion_protection
  final_snapshot_identifier = var.database_deletion_protection ? "${var.name}-final" : null

  enabled_cloudwatch_logs_exports = ["postgresql"]
}

# Answers the queries of the application (ReadReplica), a moment behind the database. It holds no data of its own: it is
# made again from the database, so it takes no last snapshot. It keeps backups for the day it is promoted.
resource "aws_db_instance" "reader" {
  count = var.database_reader ? 1 : 0

  identifier          = "${var.name}-reader"
  replicate_source_db = aws_db_instance.this.identifier
  instance_class      = var.database_instance_class

  parameter_group_name = aws_db_parameter_group.this.name

  auto_minor_version_upgrade = true # In the maintenance window: they fix vulnerabilities.

  max_allocated_storage = 100
  storage_type          = "gp3"
  storage_encrypted     = true

  iam_database_authentication_enabled = true

  ca_cert_identifier = "rds-ca-rsa2048-g1" # What signs the certificate of the database: database_ca.

  vpc_security_group_ids = [aws_security_group.database.id]
  publicly_accessible    = false
  multi_az               = var.database_multi_az

  backup_retention_period = 7
  copy_tags_to_snapshot   = true
  deletion_protection     = var.database_deletion_protection
  skip_final_snapshot     = true

  enabled_cloudwatch_logs_exports = ["postgresql"]
}
