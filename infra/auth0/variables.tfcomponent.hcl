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
    school      = string
  }))
  default = {}

  validation {
    condition = alltrue([
      for consumer in var.consumers :
      can(regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", consumer.school))
    ])
    error_message = "A consumer's school is the id of a school, as the API writes it: a UUID in lower case."
  }
}
