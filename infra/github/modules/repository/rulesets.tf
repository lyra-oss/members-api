# The ruleset of "main" is not here: it has a rule (code quality) that the provider can't express, and applying it from
# here would remove that rule. These two add what releases need.

locals {
  # The built-in "admin" repository role.
  admin_role_id = 5
}

# Takes pull requests and direct pushes. It requires no status check, which would block a direct push: the push is
# checked afterwards, and nothing is tagged unless it passes.
resource "github_repository_ruleset" "release_branches" {
  repository  = var.repository
  name        = "release branches"
  target      = "branch"
  enforcement = "active"

  conditions {
    ref_name {
      include = ["refs/heads/release/**/*"]
      exclude = []
    }
  }

  rules {
    deletion                = true
    non_fast_forward        = true
    required_signatures     = true
    required_linear_history = true
  }

  bypass_actors {
    actor_id    = local.admin_role_id
    actor_type  = "RepositoryRole"
    bypass_mode = "always"
  }
}

# A release tag never moves and is not deleted, but by the retirement of its version.
resource "github_repository_ruleset" "release_tags" {
  repository  = var.repository
  name        = "release tags"
  target      = "tag"
  enforcement = "active"

  conditions {
    ref_name {
      include = ["refs/tags/v*"]
      exclude = []
    }
  }

  rules {
    deletion         = true
    update           = true
    non_fast_forward = true
  }

  bypass_actors {
    actor_id    = local.admin_role_id
    actor_type  = "RepositoryRole"
    bypass_mode = "always"
  }

  dynamic "bypass_actors" {
    for_each = var.retirement_app_id == null ? [] : [var.retirement_app_id]

    content {
      actor_id    = bypass_actors.value
      actor_type  = "Integration"
      bypass_mode = "always"
    }
  }
}
