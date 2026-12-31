# An environment is its rules: the branches whose jobs may use its secrets, and who approves first. A job of main can
# name any of them, so a secret gets one of its own only if it needs rules that no other has.
# The secrets are added by hand: in Terraform they would be kept in its state.
locals {
  environments = {
    # The release app's key: the cut from main, candidates and the final version from a release branch.
    release = { branches = ["main", "release/*"], approval = false }
    # What main does alone: the deployments to staging, these settings, the image registry, the merges of the dependency
    # updates. A deployment runs the workflow of main, which takes only releases: from a tag, whoever pushes it would
    # choose what runs with the environment.
    staging = { branches = ["main"], approval = false }
    # What waits for an approval: the deployments to production, and the retirement of a version.
    production = { branches = ["main"], approval = true }
  }

  branch_policies = merge([for name, environment in local.environments : {
    for pattern in environment.branches : "${name}:${pattern}" => { environment = name, pattern = pattern }
  }]...)
}

data "github_user" "approver" {
  for_each = var.approvers
  username = each.value
}

resource "github_repository_environment" "this" {
  for_each = local.environments

  repository        = var.repository
  environment       = each.key
  can_admins_bypass = !each.value.approval
  # One person runs and approves: they could approve nothing otherwise.
  prevent_self_review = false

  dynamic "reviewers" {
    for_each = each.value.approval ? [true] : []

    content {
      users = [for approver in data.github_user.approver : tonumber(approver.id)]
    }
  }

  deployment_branch_policy {
    protected_branches     = false
    custom_branch_policies = true
  }
}

resource "github_repository_environment_deployment_policy" "branch" {
  for_each = local.branch_policies

  repository     = var.repository
  environment    = github_repository_environment.this[each.value.environment].environment
  branch_pattern = each.value.pattern
}
