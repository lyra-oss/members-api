# The development tenant's test accounts and the client the tests log in with. They are not part of the Stack, which
# sets an environment up and must not hold accounts: this root exists for the tenants that may have them, and a tenant
# holding real people must never be given one.
module "test_users" {
  source = "../modules/test-users"

  management_client_id = var.management_client_id
  test_users = {
    "test.user@example.com"       = { given_name = "Test", family_name = "User", role = "parent" }
    "kid.parent@example.com"      = { given_name = "Kid", family_name = "Parent", role = "parent" }
    "school.admin@example.com"    = { given_name = "School", family_name = "Admin", role = "admin" }
    "teacher.account@example.com" = { given_name = "Teacher", family_name = "Account", role = "teacher" }
    "smoke.parent@example.com"    = { given_name = "Smoke", family_name = "Parent", role = "parent" }
    "smoke.teacher@example.com"   = { given_name = "Smoke", family_name = "Teacher", role = "teacher" }
  }
}
