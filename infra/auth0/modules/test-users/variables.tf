variable "management_client_id" {
  description = "Client ID of the application Terraform itself authenticates as; it creates the users."
  type        = string
}

variable "connection_name" {
  description = "The tenant's user connection, as the tenant module names it."
  type        = string
  default     = "lyra-users"
}

variable "test_users" {
  description = "Test accounts by email, each with a role of the tenant."
  type = map(object({
    given_name  = string
    family_name = string
    role        = string
  }))
}
