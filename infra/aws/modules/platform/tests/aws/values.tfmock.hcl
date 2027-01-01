# What AWS would make up, where the module or the provider needs it to look right.
mock_resource "aws_iam_role" {
  defaults = {
    arn = "arn:aws:iam::123456789012:role/members-api"
  }
}

mock_resource "aws_cloudwatch_log_group" {
  defaults = {
    arn = "arn:aws:logs:eu-west-1:123456789012:log-group:members-api"
  }
}

mock_resource "aws_apigatewayv2_api" {
  defaults = {
    execution_arn = "arn:aws:execute-api:eu-west-1:123456789012:api"
  }
}

mock_resource "aws_rds_cluster" {
  defaults = {
    endpoint            = "members-api.cluster-abcdefghijkl.eu-west-1.rds.amazonaws.com"
    reader_endpoint     = "members-api.cluster-ro-abcdefghijkl.eu-west-1.rds.amazonaws.com"
    port                = 5432
    arn                 = "arn:aws:rds:eu-west-1:123456789012:cluster:members-api"
    cluster_resource_id = "cluster-ABCDEFGHIJKL01234"
    master_user_secret  = [{ secret_arn = "arn:aws:secretsmanager:eu-west-1:123456789012:secret:owner" }]
  }
}

mock_data "aws_availability_zones" {
  defaults = {
    names = ["eu-west-1a", "eu-west-1b", "eu-west-1c"]
  }
}

mock_data "aws_region" {
  defaults = {
    region = "eu-west-1"
  }
}

mock_data "aws_caller_identity" {
  defaults = {
    account_id = "123456789012"
  }
}

mock_resource "aws_kms_key" {
  defaults = {
    arn = "arn:aws:kms:eu-west-1:123456789012:key/00000000-0000-0000-0000-000000000000"
  }
}
