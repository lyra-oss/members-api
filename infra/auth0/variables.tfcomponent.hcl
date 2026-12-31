variable "auth0_domain" {
  type        = string
  description = "Domain of the tenant."
}

variable "auth0_client_id" {
  type        = string
  description = "Client ID of the application Terraform authenticates as."
}

variable "auth0_client_secret" {
  type        = string
  description = "Secret of that application."
  ephemeral   = true
  sensitive   = true
}

variable "consumers" {
  description = "The applications that call the API on their own behalf, by name, each with what it needs and no more."
  type = map(object({
    description = string
    permissions = set(string)
  }))
  default = {}
}
