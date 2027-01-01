locals {
  # Who the application logs in as. A migration creates it (V2), and it owns nothing.
  database_user    = "members_api"
  database_arn     = aws_cloudformation_stack.database.outputs["Arn"]
  database_service = aws_cloudformation_stack.database.outputs["Service"]
  # Who the database refuses: whoever does not come through its address in the network.
  database_outsiders = { StringNotEquals = { "aws:SourceVpc" = aws_vpc.this.id } }
  # The name of the cluster through its address in the network: its public name with the service's own word for "dsql".
  database_host = replace(
    aws_cloudformation_stack.database.outputs["Endpoint"],
    ".dsql.", ".${reverse(split(".", local.database_service))[0]}."
  )
  # AWS's driver signs each login with IAM. The function and the migrations only talk to a server whose certificate is
  # for this name and comes from Amazon's root CA. The URL names the variable that holds that certificate: the driver
  # decodes a URL's query and reads it again, which a certificate in it does not survive.
  database_url = join("", [
    "jdbc:aws-dsql:postgresql://${local.database_host}:5432/postgres?region=${data.aws_region.current.region}",
    "&sslmode=verify-full&sslfactory=org.postgresql.ssl.SingleCertValidatingFactory",
    "&sslfactoryarg=env:${local.database_ca_variable}"
  ])
  database_ca_variable = "DATABASE_CA_CERTIFICATE"
  # From https://www.amazontrust.com/repository/: what Aurora DSQL's certificates come from.
  database_ca = file("${path.module}/amazon-root-ca-1.pem")
}
