locals {
  name = "${var.name}-${var.major}"

  # What only the deployment knows. What running on Lambda asks of the application is in its application.properties.
  lambda_environment = {
    # Without a password the application logs in with IAM (IamDatabaseLogin), which needs TLS.
    SPRING_DATASOURCE_URL      = var.database.url
    SPRING_DATASOURCE_USERNAME = var.database.user
    # What the application reads is cached, and it logs in to the cache with IAM too (IamCacheLogin).
    MEMBERS_CACHE_ENABLED = "true"
    MEMBERS_CACHE_ADDRESS = var.cache.url
    MEMBERS_CACHE_NAME    = var.cache.name
    MEMBERS_CACHE_USER    = var.cache.user
    # The HTTP API compresses nothing by itself: the Lambda Web Adapter does, for a caller that accepts it.
    AWS_LWA_ENABLE_COMPRESSION = "true"
  }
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
    # Without it the function reads the database alone, and says nothing but in its log.
    aws_iam_role_policy.cache,
    # The application only checks the schema, and does not start on an older one.
    terraform_data.schema,
  ]
}
