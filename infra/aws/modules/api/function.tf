locals {
  # What running on Lambda asks of the application, whatever the environment.
  lambda_environment = {
    # Lambda freezes the process between requests, so nothing can be sent periodically.
    MANAGEMENT_OTLP_METRICS_EXPORT_ENABLED = "false"
    # API Gateway terminates TLS. Without this the links in the answers start with http.
    SERVER_FORWARD_HEADERS_STRATEGY = "native"
    # An instance of the function serves one request at a time, and each has a pool of its own.
    SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE = "2"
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

resource "aws_iam_role_policy" "logs" {
  name = "logs"
  role = aws_iam_role.api.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect   = "Allow"
      Action   = ["logs:CreateLogStream", "logs:PutLogEvents"]
      Resource = "${aws_cloudwatch_log_group.api.arn}:*"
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

  environment {
    variables = merge(local.lambda_environment, var.environment)
  }

  depends_on = [aws_iam_role_policy.logs]
}
