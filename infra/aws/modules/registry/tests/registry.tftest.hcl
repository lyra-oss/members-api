# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {}

run "never_replaces_the_image_of_a_release" {
  assert {
    condition     = aws_ecr_repository.this.image_tag_mutability == "IMMUTABLE"
    error_message = "Another image could take the tag of the one that was tested."
  }
}

run "refuses_to_keep_only_the_newest_image" {
  command = plan

  variables {
    kept_images = 1
  }

  expect_failures = [var.kept_images]
}
