output "endpoint" {
  description = "URL of the API, without the application's context path."
  value       = aws_apigatewayv2_api.api.api_endpoint
}

output "database_secret_arn" {
  description = "Secret with the login of the database's owner, for the migrations."
  value       = aws_db_instance.this.master_user_secret[0].secret_arn
}
