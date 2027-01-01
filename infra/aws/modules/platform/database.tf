# Aurora DSQL, a serverless database that speaks a part of PostgreSQL. It has no password: IAM signs every login. It is
# created through CloudFormation, as neither of Terraform's AWS providers can turn on point-in-time recovery yet.
resource "aws_cloudformation_stack" "database" {
  # No topic for its events: Terraform alone drives this stack, waits for it and reports why it failed. The exception
  # goes with the stack, once Terraform's own resources can turn on point-in-time recovery.
  #checkov:skip=CKV_AWS_124:A topic with no subscriber would tell nobody.
  name = "${var.name}-database"

  template_body = jsonencode({
    Resources = {
      Database = {
        Type = "AWS::DSQL::Cluster"
        Properties = {
          DeletionProtectionEnabled = var.database_deletion_protection
          KmsEncryptionKey          = aws_kms_key.database.arn
          RecoveryPeriodInDays      = 7 # Restores the data as it was at any moment of the last week.
          Tags                      = [{ Key = "Name", Value = var.name }]
          # Nobody logs in from outside the network, whatever their IAM permissions say, but the account's root user.
          PolicyDocument = jsonencode({
            Version = "2012-10-17"
            Statement = [{
              Effect    = "Deny"
              Principal = { AWS = "*" }
              Action    = ["dsql:DbConnect", "dsql:DbConnectAdmin"]
              Resource  = "*"
              Condition = local.database_outsiders
            }]
          })
        }
      }
    }
    Outputs = {
      Arn      = { Value = { "Fn::GetAtt" = ["Database", "ResourceArn"] } }
      Endpoint = { Value = { "Fn::GetAtt" = ["Database", "Endpoint"] } }
      Service  = { Value = { "Fn::GetAtt" = ["Database", "VpcEndpointServiceName"] } }
    }
  })
}

# The database's address inside the network: its name resolves to it there.
resource "aws_vpc_endpoint" "database" {
  vpc_id              = aws_vpc.this.id
  service_name        = local.database_service
  vpc_endpoint_type   = "Interface"
  subnet_ids          = [for subnet in aws_subnet.private : subnet.id]
  security_group_ids  = [aws_security_group.database.id]
  private_dns_enabled = true
  tags                = { Name = "${var.name}-database" }
}
