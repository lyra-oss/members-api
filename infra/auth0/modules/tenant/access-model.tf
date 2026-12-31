# The permissions (name to description) come from the code, security/permissions.json; the roles granting them, and what
# an application may be granted, are infra/auth0/access-model.yaml. Both are linked into this folder, because only what
# lives in a module is uploaded with it.
locals {
  access_model = {
    permissions = jsondecode(file("${path.module}/permissions.json"))
    roles       = yamldecode(file("${path.module}/access-model.yaml")).roles
    consumers   = yamldecode(file("${path.module}/access-model.yaml")).consumers
  }
}
