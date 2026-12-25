# What AWS would make up, where the module or the provider needs it to look right.
mock_resource "aws_iam_role" {
  defaults = {
    arn = "arn:aws:iam::123456789012:role/members-api-v0"
  }
}
