# The Valkey that the live versions cache what they read in (README, "Cache"). It only holds copies of what the database
# has, so it keeps no snapshot, and while it is away the application asks the database.
resource "aws_elasticache_subnet_group" "this" {
  name       = var.name
  subnet_ids = [for subnet in aws_subnet.private : subnet.id]
}

# Only whom AWS IAM vouches for gets in: this user has no password, and the group has no "default" user, who would ask
# for none. The id of a user who logs in with IAM is its name.
resource "aws_elasticache_user" "application" {
  user_id   = var.name
  user_name = var.name
  engine    = "valkey"
  # Every key and channel of a cache that is the application's alone, and none of the commands that manage the server.
  access_string = "on ~* &* +@all -@dangerous"

  authentication_mode {
    type = "iam"
  }
}

resource "aws_elasticache_user_group" "this" {
  engine        = "valkey"
  user_group_id = var.name
  user_ids      = [aws_elasticache_user.application.user_id]
}

resource "aws_elasticache_replication_group" "this" {
  replication_group_id = var.name
  description          = "What the API ${var.name} has read from its database."
  engine               = "valkey"
  engine_version       = "9.2"
  node_type            = var.cache_node_type
  port                 = 6379

  # A second node, in the other zone, takes over if the first one or its zone fails.
  num_cache_clusters         = 2
  automatic_failover_enabled = true
  multi_az_enabled           = true

  subnet_group_name  = aws_elasticache_subnet_group.this.name
  security_group_ids = [aws_security_group.cache.id]
  user_group_ids     = [aws_elasticache_user_group.this.user_group_id]

  # It holds names, e-mails and birthdates, also of children. A login with IAM needs TLS.
  transit_encryption_enabled = true
  at_rest_encryption_enabled = true
  kms_key_id                 = aws_kms_key.cache.arn

  auto_minor_version_upgrade = true # In the maintenance window: they fix vulnerabilities.
}

# A key of the account's own for what the cache writes to disk: the account decides who may use it, and CloudTrail
# shows each use.
resource "aws_kms_key" "cache" {
  description         = "What the cache of ${var.name} writes to disk."
  enable_key_rotation = true

  # As a key has without a policy, written out: IAM decides who of the account may use it.
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { AWS = "arn:aws:iam::${data.aws_caller_identity.current.account_id}:root" }
      Action    = "kms:*"
      Resource  = "*"
    }]
  })
}
