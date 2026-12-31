output "endpoint" {
  description = "URL of the API, without the application's context path."
  value       = aws_apigatewayv2_api.api.api_endpoint
}

output "gateway" {
  description = "Where a live version adds its route."
  value = {
    id            = aws_apigatewayv2_api.api.id
    execution_arn = aws_apigatewayv2_api.api.execution_arn
  }
}

output "network" {
  description = "Where a function runs."
  value = {
    subnet_ids        = [for subnet in aws_subnet.private : subnet.id]
    security_group_id = aws_security_group.client["function"].id
  }
}

output "database" {
  description = "How a function reaches the database: it has no password, IAM vouches for it."
  value = {
    url        = local.database_url
    reader_url = local.reader_url
    user       = local.database_user
    connect_arns = [
      for database in concat([aws_db_instance.this], aws_db_instance.reader) : join(":", [
        "arn:aws:rds-db", data.aws_region.current.region, data.aws_caller_identity.current.account_id, "dbuser",
        "${database.resource_id}/${local.database_user}"
      ])
    ]
  }
}

output "cache" {
  description = "Where a function caches what it reads: it has no password, IAM vouches for it."
  value = {
    url = join("", [
      "rediss://${aws_elasticache_replication_group.this.primary_endpoint_address}",
      ":${aws_elasticache_replication_group.this.port}"
    ])
    name         = aws_elasticache_replication_group.this.replication_group_id
    user         = aws_elasticache_user.application.user_name
    connect_arns = [aws_elasticache_replication_group.this.arn, aws_elasticache_user.application.arn]
  }
}

output "migrations_project" {
  description = "The CodeBuild project that migrates the database."
  value       = aws_codebuild_project.migrations.name

  # What a build needs to reach the source, the secret and the database.
  depends_on = [
    aws_iam_role_policy.migrations,
    aws_route_table_association.private,
    aws_route_table_association.public,
    aws_vpc_security_group_egress_rule.https,
    aws_vpc_security_group_egress_rule.database,
    aws_vpc_security_group_ingress_rule.database,
  ]
}
