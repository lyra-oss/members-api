module "tenant" {
  source = "../../modules/tenant"

  access_model         = yamldecode(file("${path.module}/../../../../security/access-model.yaml"))
  management_client_id = var.management_client_id
  test_user_password   = var.test_user_password

  test_users = {
    "test.user@example.com"       = { given_name = "Test", family_name = "User", role = "parent" }
    "kid.parent@example.com"      = { given_name = "Kid", family_name = "Parent", role = "parent" }
    "school.admin@example.com"    = { given_name = "School", family_name = "Admin", role = "admin" }
    "teacher.account@example.com" = { given_name = "Teacher", family_name = "Account", role = "teacher" }
    "smoke.parent@example.com"    = { given_name = "Smoke", family_name = "Parent", role = "parent" }
    "smoke.teacher@example.com"   = { given_name = "Smoke", family_name = "Teacher", role = "teacher" }
  }
}
