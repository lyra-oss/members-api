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
    url  = local.database_url
    user = local.database_user
    # The driver of that URL, and which SQL Hibernate writes for the database. The application's code knows neither.
    driver  = "software.amazon.dsql.jdbc.DSQLConnector"
    dialect = "software.amazon.dsql.hibernate.dialect.AuroraDSQLDialect"
    arn     = local.database_arn
    # What the URL reads the server's CA from.
    environment = tomap({ (local.database_ca_variable) = local.database_ca })
  }
}

output "migrations_project" {
  description = "The CodeBuild project that migrates the database."
  value       = aws_codebuild_project.migrations.name

  # What a build needs to reach the source, the secret and the database.
  depends_on = [
    aws_vpc_endpoint.database,
    aws_iam_role_policy.migrations,
    aws_route_table_association.private,
    aws_route_table_association.public,
    aws_vpc_security_group_egress_rule.https,
    aws_vpc_security_group_egress_rule.database,
    aws_vpc_security_group_ingress_rule.database,
  ]
}
