# Offline: the provider is mocked, so nothing here needs an app or credentials.
mock_provider "github" {
  mock_data "github_user" {
    defaults = { id = "1234" }
  }
}

variables {
  approvers         = ["owner"]
  retirement_app_id = null
}

run "release_branches_take_direct_pushes_but_no_rewrite" {
  assert {
    condition = (
      length(github_repository_ruleset.release_branches.rules[0].required_status_checks) == 0 &&
      length(github_repository_ruleset.release_branches.rules[0].pull_request) == 0
    )
    error_message = "A required check or pull request would block a direct push to a release branch."
  }
  assert {
    condition = (
      github_repository_ruleset.release_branches.rules[0].non_fast_forward &&
      github_repository_ruleset.release_branches.rules[0].deletion &&
      github_repository_ruleset.release_branches.rules[0].required_signatures
    )
    error_message = "A release branch could be rewritten, deleted or hold an unsigned commit."
  }
}

run "only_admins_bypass_until_the_retirement_app_exists" {
  assert {
    condition = (
      github_repository_ruleset.release_tags.rules[0].deletion &&
      github_repository_ruleset.release_tags.rules[0].update &&
      [for actor in github_repository_ruleset.release_tags.bypass_actors : actor.actor_type] == ["RepositoryRole"]
    )
    error_message = "A release tag could be moved or deleted by more than an admin."
  }
}

run "lets_the_retirement_app_bypass_the_tags_and_nothing_else" {
  variables {
    retirement_app_id = 99
  }

  assert {
    condition = contains([
      for actor in github_repository_ruleset.release_tags.bypass_actors : "${actor.actor_type}:${actor.actor_id}"
    ], "Integration:99")
    error_message = "The retirement of a version could not delete its tags."
  }
  assert {
    condition = alltrue([
      for actor in github_repository_ruleset.release_branches.bypass_actors : actor.actor_type == "RepositoryRole"
    ])
    error_message = "An app could rewrite a release branch."
  }
}

run "asks_for_approval_before_production" {
  assert {
    condition = (
      length(github_repository_environment.this["production"].reviewers) == 1 &&
      !github_repository_environment.this["production"].can_admins_bypass
    )
    error_message = "A deployment to production, or the retirement of a version, would not wait for an approval."
  }
}

run "lets_only_main_use_staging_and_production" {
  assert {
    condition = [
      for key in keys(github_repository_environment_deployment_policy.branch) : key
      if startswith(key, "staging:") || startswith(key, "production:")
    ] == ["production:main", "staging:main"]
    error_message = "Something but main could deploy, change the infrastructure or merge a pull request."
  }
}

run "has_no_two_environments_with_the_same_rules" {
  assert {
    condition     = length(distinct(values(local.environments))) == length(local.environments)
    error_message = "A second environment with the same rules protects nothing more: use the one that has them."
  }
}
