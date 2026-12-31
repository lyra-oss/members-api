# Who reaches the database and the cache. Both clients also go out on HTTPS, and nothing reaches either of them.
locals {
  clients = {
    function   = "The function: reaches the database, the cache and, for the token issuer, HTTPS"
    migrations = "The migrations: reach the database and, for the source and Maven Central, HTTPS"
  }
}

# The group of whatever names none lets nothing in or out.
resource "aws_default_security_group" "this" {
  vpc_id = aws_vpc.this.id
}

resource "aws_security_group" "client" {
  for_each = local.clients

  name        = "${var.name}-${each.key}"
  description = each.value
  vpc_id      = aws_vpc.this.id
}

resource "aws_vpc_security_group_egress_rule" "https" {
  for_each = local.clients

  security_group_id = aws_security_group.client[each.key].id
  description       = "HTTPS"
  cidr_ipv4         = "0.0.0.0/0"
  ip_protocol       = "tcp"
  from_port         = 443
  to_port           = 443
}

resource "aws_vpc_security_group_egress_rule" "database" {
  for_each = local.clients

  security_group_id            = aws_security_group.client[each.key].id
  description                  = "The database"
  referenced_security_group_id = aws_security_group.database.id
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
}

resource "aws_security_group" "database" {
  name        = "${var.name}-database"
  description = "The database: only its clients reach it"
  vpc_id      = aws_vpc.this.id
}

resource "aws_vpc_security_group_ingress_rule" "database" {
  for_each = local.clients

  security_group_id            = aws_security_group.database.id
  description                  = "From the ${each.key}"
  referenced_security_group_id = aws_security_group.client[each.key].id
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
}

# Only the functions cache: the migrations have no business there.
resource "aws_security_group" "cache" {
  name        = "${var.name}-cache"
  description = "The cache: only the function reaches it"
  vpc_id      = aws_vpc.this.id
}

resource "aws_vpc_security_group_egress_rule" "cache" {
  security_group_id            = aws_security_group.client["function"].id
  description                  = "The cache"
  referenced_security_group_id = aws_security_group.cache.id
  ip_protocol                  = "tcp"
  from_port                    = aws_elasticache_replication_group.this.port
  to_port                      = aws_elasticache_replication_group.this.port
}

resource "aws_vpc_security_group_ingress_rule" "cache" {
  security_group_id            = aws_security_group.cache.id
  description                  = "From the function"
  referenced_security_group_id = aws_security_group.client["function"].id
  ip_protocol                  = "tcp"
  from_port                    = aws_elasticache_replication_group.this.port
  to_port                      = aws_elasticache_replication_group.this.port
}
