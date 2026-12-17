variable "access_model" {
  description = "Permissions (name to description, security/permissions.json) and the roles granting them (infra/auth0/access-model.yaml)."
  type = object({
    permissions = map(string)
    roles = map(object({
      description = string
      permissions = list(string)
    }))
  })

  validation {
    condition = alltrue(flatten([
      for role in var.access_model.roles : [
        for permission in role.permissions : contains(keys(var.access_model.permissions), permission)
      ]
    ]))
    error_message = "Every permission of a role must be declared under permissions."
  }
}

variable "api_identifier" {
  description = "Audience of the Members API. Auth0 does not allow changing it once the API exists."
  type        = string
  default     = "https://api.lyra.edu/members"
}

variable "token_lifetime" {
  description = "Lifetime of the API's access tokens, in seconds."
  type        = number
  default     = 3600
}

variable "management_client_id" {
  description = "Client ID of the application Terraform itself authenticates as; it creates the users."
  type        = string
}

variable "test_users" {
  description = "Test accounts by email. Leave empty for any tenant holding real people."
  type = map(object({
    given_name  = string
    family_name = string
    role        = string
  }))
  default = {}
}

variable "test_user_passwords" {
  description = "Password of each test user, by email: one each, so that one leaking says nothing about the others."
  type        = map(string)
  sensitive   = true
  default     = {}

  validation {
    condition     = alltrue([for email in keys(var.test_users) : contains(keys(var.test_user_passwords), email)])
    error_message = "Every test user needs a password in test_user_passwords."
  }
}
