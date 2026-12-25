# What this version runs, recorded only once its database, function and path are in place: after a failed change it
# still says what ran before. A deployment starts from it (.github/workflows/deploy.yml). An input of the root would not
# do: Terraform saves the new value of an output also when the change behind it fails.
resource "terraform_data" "running" {
  input = { release = var.release, commit = var.commit }

  depends_on = [
    aws_lambda_function.api,
    aws_apigatewayv2_route.version,
    aws_lambda_permission.gateway,
  ]
}

output "running" {
  description = "The release and commit of this version that last went through."
  value       = terraform_data.running.output
}
