# The module checks what a value may be: a Stack's variables take no validation.
variable "environment" {
  type        = string
  description = "Which environment the deployment is."
}

variable "account" {
  type        = string
  description = "The AWS account of the environment."
}

variable "identity_token" {
  type        = string
  description = "What HCP Terraform shows AWS to log in."
  ephemeral   = true
}

variable "issuer" {
  type        = string
  description = "Production's token issuer. Staging's is pinned in modules/environment/main.tf."
  default     = null
}

variable "image_repository" {
  type        = string
  description = "The repository of the images: the output \"repository_url\" of the registry's workspace."
}

# No default on purpose: a run that does not say what runs must stop, not remove or release something.
variable "services" {
  type        = map(object({ release = string, commit = string }))
  description = "The live versions, one for each major version."
}
