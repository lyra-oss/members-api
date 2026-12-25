variable "approvers" {
  description = "Logins of who approves a deployment to production and the retirement of a version."
  type        = set(string)
  default     = ["tamamico"]
}

variable "retirement_app_id" {
  description = "App ID of the GitHub App that may delete release tags, once it exists."
  type        = number
  default     = null
}
