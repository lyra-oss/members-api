variable "access_model" {
  description = "Permissions (name to description) and the roles granting them: security/access-model.yaml."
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

variable "test_user_password" {
  description = "Password shared by the test users."
  type        = string
  sensitive   = true
  default     = null

  validation {
    condition     = length(var.test_users) == 0 || var.test_user_password != null
    error_message = "test_user_password is required when there are test users."
  }
}

variable "test_user_password_version" {
  description = "Raise it to send a changed test_user_password to Auth0."
  type        = number
  default     = 1
}
