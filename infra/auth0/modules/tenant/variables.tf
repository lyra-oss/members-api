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
