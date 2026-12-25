# Each environment says who may use what it holds: the branches and tags that deploy to it, and who approves first.
# Their secrets (the apps' keys) are added by hand: in Terraform they would be kept in its state.
locals {
  environments = {
    # The release app's key: the cut from main, candidates and the final version from a release branch.
    release = { branches = ["main", "release/*"], tags = [], approval = false }
    # Only what is tagged is deployed.
    staging    = { branches = [], tags = ["v*"], approval = false }
    production = { branches = [], tags = ["v*"], approval = true }
    # The key of the app that may delete tags.
    retirement = { branches = ["main"], tags = [], approval = true }
  }

  branch_policies = merge([for name, environment in local.environments : {
    for pattern in environment.branches : "${name}:${pattern}" => { environment = name, pattern = pattern }
  }]...)

  tag_policies = merge([for name, environment in local.environments : {
    for pattern in environment.tags : "${name}:${pattern}" => { environment = name, pattern = pattern }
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

resource "github_repository_environment_deployment_policy" "tag" {
  for_each = local.tag_policies

  repository  = var.repository
  environment = github_repository_environment.this[each.value.environment].environment
  tag_pattern = each.value.pattern
}
