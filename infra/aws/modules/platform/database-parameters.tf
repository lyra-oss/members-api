# The settings of the database's log (database.tf), each written out: Checkov reads no dynamic block.
resource "aws_rds_cluster_parameter_group" "this" {
  name_prefix = "${var.name}-"
  family      = "aurora-postgresql18"

  # Nobody connects without encryption.
  parameter {
    name  = "rds.force_ssl"
    value = "1"
  }
  parameter {
    name  = "log_statement"
    value = local.database_parameters.log_statement
  }
  parameter {
    name  = "log_min_duration_statement"
    value = local.database_parameters.log_min_duration_statement
  }
  parameter {
    name  = "log_parameter_max_length"
    value = local.database_parameters.log_parameter_max_length
  }
  parameter {
    name  = "log_parameter_max_length_on_error"
    value = local.database_parameters.log_parameter_max_length_on_error
  }
  parameter {
    name  = "log_error_verbosity"
    value = local.database_parameters.log_error_verbosity
  }

  lifecycle {
    create_before_destroy = true
  }
}
