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
