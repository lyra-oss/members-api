# Generated here so that nobody has to choose, copy or store them: the tests read them from the outputs. One per
# user, so that one leaking says nothing about the others.
resource "random_password" "test" {
  for_each = var.test_users

  length = 32
  # Only characters that need no quoting in a shell, and enough kinds for the connection's password policy.
  override_special = "-_"
  min_lower        = 1
  min_upper        = 1
  min_numeric      = 1
  min_special      = 1
}
