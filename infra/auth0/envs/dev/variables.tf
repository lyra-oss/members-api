variable "management_client_id" {
  description = "Client ID of the Terraform application; set on the HCP Terraform workspace."
  type        = string
}

variable "test_user_password" {
  description = "Password of the test users; set on the HCP Terraform workspace."
  type        = string
  sensitive   = true
}
