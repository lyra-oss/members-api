variable "name" {
  description = "Name of the repository."
  type        = string
  default     = "members-api"
}

variable "environment_account_ids" {
  description = "The other AWS accounts whose functions run the images. None when they run in this one."
  type        = list(string)
  default     = []

  validation {
    condition     = alltrue([for account in var.environment_account_ids : can(regex("^[0-9]{12}$", account))])
    error_message = "An AWS account is twelve digits."
  }
}
