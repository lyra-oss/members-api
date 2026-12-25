resource "aws_security_group" "function" {
  name        = "${var.name}-function"
  description = "The function: reaches the database and HTTPS, and nothing reaches it"
  vpc_id      = aws_vpc.this.id
}

resource "aws_vpc_security_group_egress_rule" "function_to_https" {
  security_group_id = aws_security_group.function.id
  description       = "The token issuer"
  cidr_ipv4         = "0.0.0.0/0"
  ip_protocol       = "tcp"
  from_port         = 443
  to_port           = 443
}

resource "aws_vpc_security_group_egress_rule" "function_to_database" {
  security_group_id            = aws_security_group.function.id
  description                  = "The database"
  referenced_security_group_id = aws_security_group.database.id
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
}

resource "aws_security_group" "migrations" {
  name        = local.migrations_name
  description = "The migrations: reach the database and HTTPS, and nothing reaches them"
  vpc_id      = aws_vpc.this.id
}

resource "aws_vpc_security_group_egress_rule" "migrations_to_https" {
  security_group_id = aws_security_group.migrations.id
  description       = "The source and Maven Central"
  cidr_ipv4         = "0.0.0.0/0"
  ip_protocol       = "tcp"
  from_port         = 443
  to_port           = 443
}

resource "aws_vpc_security_group_egress_rule" "migrations_to_database" {
  security_group_id            = aws_security_group.migrations.id
  description                  = "The database"
  referenced_security_group_id = aws_security_group.database.id
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
}

resource "aws_security_group" "database" {
  name        = "${var.name}-database"
  description = "The database: only the function and the migrations reach it"
  vpc_id      = aws_vpc.this.id
}

resource "aws_vpc_security_group_ingress_rule" "database_from_function" {
  security_group_id            = aws_security_group.database.id
  description                  = "The function"
  referenced_security_group_id = aws_security_group.function.id
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
}

resource "aws_vpc_security_group_ingress_rule" "database_from_migrations" {
  security_group_id            = aws_security_group.database.id
  description                  = "The migrations"
  referenced_security_group_id = aws_security_group.migrations.id
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
}
