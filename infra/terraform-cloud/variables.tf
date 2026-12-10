variable "organization" {
  description = "HCP Terraform organization."
  type        = string
}

variable "project" {
  description = "Existing HCP Terraform project that holds the workspaces."
  type        = string
}

variable "auth0_dev_domain" {
  type    = string
  default = "dev-ukjpr4q6tsnlrp5h.us.auth0.com"
}

variable "auth0_dev_client_id" {
  description = "Client ID of the Terraform machine-to-machine application in the dev tenant."
  type        = string
  default     = "L0GdkxTFKysEdqabh8BtMWoHdJxnbT61"
}

variable "auth0_dev_client_secret" {
  description = "Its client secret. Never commit it: pass it as TF_VAR_auth0_dev_client_secret."
  type        = string
  sensitive   = true
  ephemeral   = true
}

variable "test_user_password" {
  description = "Password of the dev test users: pass it as TF_VAR_test_user_password."
  type        = string
  sensitive   = true
  ephemeral   = true
}

variable "auth0_dev_secrets_version" {
  description = "The secrets are write-only: raise this to send changed ones."
  type        = number
  default     = 1
}
