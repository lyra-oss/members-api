variable "management_client_id" {
  description = "Client ID of the Terraform application; set on the workspace by infra/terraform-cloud."
  type        = string
}

variable "test_user_password" {
  description = "Password of the test users; set on the workspace by infra/terraform-cloud."
  type        = string
  sensitive   = true
}
