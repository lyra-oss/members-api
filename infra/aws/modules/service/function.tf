locals {
  name = "${var.name}-${var.major}"

  # What only the deployment knows. What running on Lambda asks of the application is in its application.properties.
  lambda_environment = merge(var.database.environment, {
    # There is no password: the driver signs each login with the function's role.
    SPRING_DATASOURCE_URL               = var.database.url
    SPRING_DATASOURCE_USERNAME          = var.database.user
    SPRING_DATASOURCE_DRIVER_CLASS_NAME = var.database.driver
    SPRING_JPA_DATABASE_PLATFORM        = var.database.dialect
    # The HTTP API compresses nothing by itself: the Lambda Web Adapter does, for a caller that accepts it.
    AWS_LWA_ENABLE_COMPRESSION = "true"
  })
}

resource "aws_cloudwatch_log_group" "api" {
  name              = "/aws/lambda/${local.name}"
  retention_in_days = 30
}

resource "aws_lambda_function" "api" {
  function_name = local.name
  role          = aws_iam_role.api.arn
  package_type  = "Image"
  image_uri     = var.image_uri
  architectures = [var.architecture]
  memory_size   = var.memory_size
  timeout       = 30 # An HTTP API does not wait longer for an answer.

  vpc_config {
    subnet_ids         = var.network.subnet_ids
    security_group_ids = [var.network.security_group_id]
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
