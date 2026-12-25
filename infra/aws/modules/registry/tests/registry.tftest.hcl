# Offline: the provider is mocked, so nothing here needs an account or credentials.
mock_provider "aws" {
  mock_data "aws_region" {
    defaults = {
      region = "eu-west-1"
    }
  }
}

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

run "keeps_every_release_until_its_version_is_retired" {
  assert {
    condition = alltrue([
      for rule in jsondecode(aws_ecr_lifecycle_policy.this.policy).rules : rule.selection.tagStatus == "untagged"
    ])
    error_message = "The image of a version that runs could be deleted, and its function would stop."
  }
}

run "gives_no_other_account_the_images_unless_named" {
  assert {
    condition     = length(aws_ecr_repository_policy.pull) == 0
    error_message = "Another account could pull the images."
  }
}

run "lets_the_environments_and_their_functions_pull_and_nothing_else" {
  variables {
    environment_account_ids = ["111111111111", "222222222222"]
  }

  assert {
    condition = alltrue([
      for statement in jsondecode(aws_ecr_repository_policy.pull[0].policy).Statement :
      statement.Action == ["ecr:BatchGetImage", "ecr:GetDownloadUrlForLayer"]
    ])
    error_message = "An environment could change an image."
  }
  assert {
    condition = (
      jsondecode(aws_ecr_repository_policy.pull[0].policy).Statement[0].Principal.AWS
      == ["arn:aws:iam::111111111111:root", "arn:aws:iam::222222222222:root"]
    )
    error_message = "Another account than the environments' could pull the images."
  }
  assert {
    condition = (
      jsondecode(aws_ecr_repository_policy.pull[0].policy).Statement[1].Condition.ArnLike["aws:sourceARN"] == [
        "arn:aws:lambda:eu-west-1:111111111111:function:members-api-*",
        "arn:aws:lambda:eu-west-1:222222222222:function:members-api-*",
      ]
    )
    error_message = "A function of another application or account could pull the images."
  }
}

run "refuses_an_account_that_is_none" {
  command = plan

  variables {
    environment_account_ids = ["*"]
  }

  expect_failures = [var.environment_account_ids]
}

run "lets_only_main_retire_and_only_delete_images" {
  assert {
    condition = (
      jsondecode(aws_iam_role.retire.assume_role_policy).Statement[0].Condition
      == jsondecode(aws_iam_role.push.assume_role_policy).Statement[0].Condition
    )
    error_message = "Something but a job of main could delete the images."
  }
  assert {
    condition = (
      flatten([for statement in jsondecode(aws_iam_role_policy.retire.policy).Statement : statement.Action])
      == ["ecr:BatchDeleteImage", "ecr:ListImages"]
    )
    error_message = "The retirement could do more than delete images."
  }
}
