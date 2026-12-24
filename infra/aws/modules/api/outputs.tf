output "endpoint" {
  description = "URL of the API, without the application's context path."
  value       = aws_apigatewayv2_api.api.api_endpoint
}
