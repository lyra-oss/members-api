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
    "jdbc:postgresql://${aws_rds_cluster.this.endpoint}:${aws_rds_cluster.this.port}",
    "/${aws_rds_cluster.this.database_name}?${local.database_options}"
  ])
  # Null unless asked for. The name answers with the instance that does not write, also after a failover.
  reader_url = var.database_reader ? join("", [
    "jdbc:postgresql://${aws_rds_cluster.this.reader_endpoint}:${aws_rds_cluster.this.port}",
    "/${aws_rds_cluster.this.database_name}?${local.database_options}"
  ]) : null
  # One instance writes. A second one, in another zone, takes over if the first or its zone fails, and is the one
  # that answers the queries.
  database_instances = var.database_multi_az || var.database_reader ? 2 : 1
  # From https://truststore.pki.rds.amazonaws.com. Each Region has its own, so a plan for another one stops here.
  database_ca = "${path.module}/rds-ca-rsa2048-g1-${data.aws_region.current.region}.pem"
  # Those of the log, which goes to CloudWatch, show every statement that takes long, so that one that misses an index
  # shows. Never a value: names, e-mails and birthdates, also of children, are values of statements.
  database_parameters = {
    log_statement                     = "none"  # Not every statement: only those that take long.
    log_min_duration_statement        = "500"   # Milliseconds. What the API asks takes a few.
    log_parameter_max_length          = "0"     # Not the values that a slow statement was run with,
    log_parameter_max_length_on_error = "0"     # nor those of one that failed.
    log_error_verbosity               = "terse" # No DETAIL, which names the value that a unique constraint refused.
  }
}

resource "aws_db_subnet_group" "this" {
  name       = var.name
  subnet_ids = [for subnet in aws_subnet.private : subnet.id]
}

# Aurora PostgreSQL: the instances share one storage, which keeps copies of the data in three zones.
resource "aws_rds_cluster" "this" {
  cluster_identifier = var.name
  engine             = "aurora-postgresql"
  # AWS moves it to newer minor versions (the instances allow it), and Terraform does not move it back.
  engine_version = "18.6"
  database_name  = "members"

  db_cluster_parameter_group_name = aws_rds_cluster_parameter_group.this.name

  storage_encrypted = true
  kms_key_id        = aws_kms_key.database.arn

  # The owner of the tables, whom only the migrations log in as. RDS makes up the password, keeps it in Secrets Manager
  # and changes it (below), so it is in no variable, state or output. The application has none: IAM vouches for it.
  master_username                     = "members"
  manage_master_user_password         = true
  iam_database_authentication_enabled = true

  db_subnet_group_name   = aws_db_subnet_group.this.name
  vpc_security_group_ids = [aws_security_group.database.id]

  backup_retention_period   = 7
  copy_tags_to_snapshot     = true
  deletion_protection       = var.database_deletion_protection
  skip_final_snapshot       = !var.database_deletion_protection
  final_snapshot_identifier = var.database_deletion_protection ? "${var.name}-final" : null

  enabled_cloudwatch_logs_exports = ["postgresql"]
}

# Every day instead of RDS's every week. Only a migration reads it, as it starts. Aurora sets its own schedule once an
# instance is available, so this one comes after.
resource "aws_secretsmanager_secret_rotation" "owner" {
  secret_id          = local.owner_secret_arn
  rotate_immediately = false
  depends_on         = [aws_rds_cluster_instance.this]

  rotation_rules {
    schedule_expression = "rate(1 day)"
  }
}

# Which of them writes is Aurora's to say, and changes with a failover, so neither is named after what it does.
resource "aws_rds_cluster_instance" "this" {
  count = local.database_instances

  identifier         = "${var.name}-${count.index}"
  cluster_identifier = aws_rds_cluster.this.id
  engine             = aws_rds_cluster.this.engine
  instance_class     = var.database_instance_class
  availability_zone  = local.zones[count.index]

  auto_minor_version_upgrade = true # In the maintenance window: they fix vulnerabilities.

  ca_cert_identifier  = "rds-ca-rsa2048-g1" # What signs the certificate of the database: database_ca.
  publicly_accessible = false
}
