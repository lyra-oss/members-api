# Lambda tells every function how it started it, and the application has its settings for AWS from that
# (application.properties). Floci does not, so here Terraform does. AWS refuses a function that sets this itself.
resource "aws_lambda_function" "api" {
  environment {
    variables = merge(local.lambda_environment, var.environment, {
      AWS_LAMBDA_INITIALIZATION_TYPE = "on-demand"
    })
  }
}
