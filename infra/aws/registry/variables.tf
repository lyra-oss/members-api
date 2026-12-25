# No default on purpose: a run that leaves it out would take the images away from the environments.
variable "environment_account_ids" {
  description = "The AWS accounts whose functions run the images."
  type        = list(string)
}
