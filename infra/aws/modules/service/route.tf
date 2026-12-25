# Sends the requests of this version's path to its function: routes and authorization are the application's.
resource "aws_apigatewayv2_integration" "function" {
  api_id                 = var.gateway.id
  integration_type       = "AWS_PROXY"
  integration_uri        = aws_lambda_function.api.invoke_arn
  payload_format_version = "2.0"
}

resource "aws_apigatewayv2_route" "version" {
  api_id    = var.gateway.id
  route_key = "ANY /${var.major}/{proxy+}"
  target    = "integrations/${aws_apigatewayv2_integration.function.id}"
}

resource "aws_lambda_permission" "gateway" {
  statement_id  = "AllowThisApi"
  action        = "lambda:InvokeFunction"
  function_name = aws_lambda_function.api.function_name
  principal     = "apigateway.amazonaws.com"
  source_arn    = "${var.gateway.execution_arn}/*"
}
