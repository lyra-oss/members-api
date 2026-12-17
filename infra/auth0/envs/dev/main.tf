locals {
  test_users = {
    "test.user@example.com"       = { given_name = "Test", family_name = "User", role = "parent" }
    "kid.parent@example.com"      = { given_name = "Kid", family_name = "Parent", role = "parent" }
    "school.admin@example.com"    = { given_name = "School", family_name = "Admin", role = "admin" }
    "teacher.account@example.com" = { given_name = "Teacher", family_name = "Account", role = "teacher" }
    "smoke.parent@example.com"    = { given_name = "Smoke", family_name = "Parent", role = "parent" }
    "smoke.teacher@example.com"   = { given_name = "Smoke", family_name = "Teacher", role = "teacher" }
  }
}

# Generated here so that nobody has to choose, copy or store them: the tests read them from the outputs.
resource "random_password" "test_users" {
  for_each = local.test_users

  length = 32
  # Only characters that need no quoting in a shell, and enough kinds for the connection's password policy.
  override_special = "-_"
  min_lower        = 1
  min_upper        = 1
  min_numeric      = 1
  min_special      = 1
}

module "tenant" {
  source = "../../modules/tenant"

  access_model = {
    permissions = jsondecode(file("${path.module}/../../../../security/permissions.json"))
    roles       = yamldecode(file("${path.module}/../../access-model.yaml")).roles
  }
  management_client_id = var.management_client_id
  test_users           = local.test_users
  test_user_passwords  = { for email, password in random_password.test_users : email => password.result }
}
