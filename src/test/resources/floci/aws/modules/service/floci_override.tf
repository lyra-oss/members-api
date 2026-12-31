# Lambda tells every function how it started it, and the application has its settings for AWS from that
# (application.properties). Floci does not, so here Terraform does. AWS refuses a function that sets this itself.
# Floci calls its cache "localhost", which in a function is the function, and signs its certificate with a CA of its
# own: the one that stands for the database's here (TerraformRoot).
resource "aws_lambda_function" "api" {
  environment {
    variables = merge(local.lambda_environment, var.environment, {
      AWS_LAMBDA_INITIALIZATION_TYPE = "on-demand"
      MEMBERS_CACHE_ADDRESS          = replace(var.cache.url, "localhost", "floci")
      MEMBERS_CACHE_CA               = file("${path.module}/../platform/rds-ca-rsa2048-g1-eu-west-1.pem")
    })
  }
}
