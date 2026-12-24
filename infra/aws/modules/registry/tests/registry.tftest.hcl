# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {}

run "never_replaces_the_image_of_a_release" {
  assert {
    condition     = aws_ecr_repository.this.image_tag_mutability == "IMMUTABLE"
    error_message = "Another image could take the tag of the one that was tested."
  }
}

run "lets_only_main_of_this_repository_push" {
  assert {
    condition = alltrue([
      for subject in jsondecode(
        aws_iam_role.push.assume_role_policy
      ).Statement[0].Condition.StringEquals["token.actions.githubusercontent.com:sub"] :
      can(regex("^repo:lyra-oss(@[0-9]+)?/members-api(@[0-9]+)?:ref:refs/heads/main$", subject))
    ])
    error_message = "A pull request or another repository could push the image of a release."
  }
}

run "refuses_to_keep_only_the_newest_image" {
  command = plan

  variables {
    kept_images = 1
  }

  expect_failures = [var.kept_images]
}
