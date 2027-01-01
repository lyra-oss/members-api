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
    connect_arn = join(":", [
      "arn:aws:rds-db", data.aws_region.current.region, data.aws_caller_identity.current.account_id, "dbuser",
      "${aws_rds_cluster.this.cluster_resource_id}/${local.database_user}"
    ])
  }
}

output "migrations_project" {
  description = "The CodeBuild project that migrates the database."
  value       = aws_codebuild_project.migrations.name

  # What a build needs to reach the source, the secret and the database.
  # A cluster has an address before it has an instance that answers there.
  depends_on = [
    aws_rds_cluster_instance.this,
    aws_iam_role_policy.migrations,
    aws_route_table_association.private,
    aws_route_table_association.public,
    aws_vpc_security_group_egress_rule.https,
    aws_vpc_security_group_egress_rule.database,
    aws_vpc_security_group_ingress_rule.database,
  ]
}
