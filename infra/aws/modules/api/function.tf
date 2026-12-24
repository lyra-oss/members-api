locals {
  # What running on Lambda asks of the application, whatever the environment.
  lambda_environment = {
    # One line of JSON per entry, stack trace included. CloudWatch finds the fields in it, and only this format prints
    # who made the request (JwtMdcFilter).
    LOGGING_STRUCTURED_FORMAT_CONSOLE = "ecs"
    # Lambda freezes the process between requests, so nothing can be sent periodically.
    MANAGEMENT_OTLP_METRICS_EXPORT_ENABLED = "false"
    # API Gateway terminates TLS. Without this the links in the answers start with http.
    SERVER_FORWARD_HEADERS_STRATEGY = "native"
    # An instance of the function serves one request at a time, and each has a pool of its own.
    SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE = "2"
    # Without a password the application logs in with IAM (IamDatabaseLogin), which needs TLS.
    SPRING_DATASOURCE_URL      = local.database_url
    SPRING_DATASOURCE_USERNAME = local.database_user
  }
}

resource "aws_cloudwatch_log_group" "api" {
  name              = "/aws/lambda/${var.name}"
  retention_in_days = 30
}

resource "aws_iam_role" "api" {
  name = var.name
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Action    = "sts:AssumeRole"
      Principal = { Service = "lambda.amazonaws.com" }
    }]
  })
}

# Lets the function write its log and have an address in the network.
resource "aws_iam_role_policy_attachment" "network" {
  role       = aws_iam_role.api.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AWSLambdaVPCAccessExecutionRole"
}

data "aws_region" "current" {}
data "aws_caller_identity" "current" {}

resource "aws_iam_role_policy" "database" {
  name = "database"
  role = aws_iam_role.api.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = "rds-db:connect"
      Resource = join(":", [
        "arn:aws:rds-db", data.aws_region.current.region, data.aws_caller_identity.current.account_id, "dbuser",
        "${aws_db_instance.this.resource_id}/${local.database_user}"
      ])
    }]
  })
}

resource "aws_lambda_function" "api" {
  function_name = var.name
  role          = aws_iam_role.api.arn
  package_type  = "Image"
  image_uri     = var.image_uri
  architectures = [var.architecture]
  memory_size   = var.memory_size
  timeout       = 30 # An HTTP API does not wait longer for an answer.

  vpc_config {
    subnet_ids         = [for subnet in aws_subnet.private : subnet.id]
    security_group_ids = [aws_security_group.function.id]
  }

  environment {
    variables = merge(local.lambda_environment, var.environment)
  }

  depends_on = [
    # Also when it is destroyed: Lambda needs the permission to give the addresses back.
    aws_iam_role_policy_attachment.network,
    aws_cloudwatch_log_group.api,
    # The application only checks the schema, and does not start on an older one.
    terraform_data.schema,
  ]
}
