variable "environment" {
  description = "Which environment the workspace is."
  type        = string

  validation {
    condition     = contains(["staging"], var.environment)
    error_message = "Only staging has a token issuer so far."
  }
}

variable "image_repository" {
  description = "The repository of the images: the output \"repository_url\" of the registry's workspace."
  type        = string
}

# No default on purpose: a run that does not say what runs must stop, not remove or release something.
variable "services" {
  description = "The live versions, one for each major version: for \"v0\", the release to run and its commit."
  type        = map(object({ release = string, commit = string }))
}
