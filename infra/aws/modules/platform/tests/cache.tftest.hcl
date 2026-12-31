# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {
  source = "./tests/aws"
}

run "lets_in_only_who_iam_vouches_for" {
  assert {
    condition     = aws_elasticache_user.application.authentication_mode[0].type == "iam"
    error_message = "The cache would take a password."
  }
  assert {
    condition = (
      aws_elasticache_user.application.user_id == aws_elasticache_user.application.user_name
      && aws_elasticache_user_group.this.user_ids == toset([aws_elasticache_user.application.user_id])
      && aws_elasticache_replication_group.this.user_group_ids == toset([aws_elasticache_user_group.this.user_group_id])
    )
    error_message = "Someone else could log in, or the application could not: IAM needs an id that is the name."
  }
  assert {
    condition     = aws_elasticache_user.application.access_string == "on ~* &* +@all -@dangerous"
    error_message = "The application could manage the server, or not listen for the locks of its cache."
  }
}

run "encrypts_what_it_holds_and_sends" {
  assert {
    condition = (
      aws_elasticache_replication_group.this.transit_encryption_enabled
      && aws_elasticache_replication_group.this.at_rest_encryption_enabled == "true"
    )
    error_message = "Names and birthdates would cross the network or sit on a disk in the clear."
  }
  assert {
    condition = (
      aws_elasticache_replication_group.this.kms_key_id == aws_kms_key.cache.arn
      && aws_kms_key.cache.enable_key_rotation
    )
    error_message = "What the cache writes to disk would not have a key of the account's own, renewed every year."
  }
  assert {
    condition     = startswith(output.cache.url, "rediss://") && endswith(output.cache.url, ":6379")
    error_message = "The application would not use TLS, or the wrong port."
  }
}

run "survives_the_loss_of_a_node_or_a_zone" {
  assert {
    condition = (
      aws_elasticache_replication_group.this.num_cache_clusters == 2
      && aws_elasticache_replication_group.this.automatic_failover_enabled
      && aws_elasticache_replication_group.this.multi_az_enabled
    )
    error_message = "No second node in another zone would take over."
  }
  assert {
    condition = (
      length(distinct([for subnet in aws_subnet.private : subnet.availability_zone])) > 1
      && aws_elasticache_subnet_group.this.subnet_ids == toset([for subnet in aws_subnet.private : subnet.id])
    )
    error_message = "Both nodes could end up in one zone."
  }
}

run "keeps_the_cache_out_of_reach" {
  assert {
    condition     = aws_elasticache_replication_group.this.security_group_ids == toset([aws_security_group.cache.id])
    error_message = "Another security group could open the cache."
  }
  assert {
    condition = (
      aws_vpc_security_group_ingress_rule.cache.referenced_security_group_id
      == aws_security_group.client["function"].id
    )
    error_message = "Something other than the function reaches the cache."
  }
}
