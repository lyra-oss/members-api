variable "environment" {
  description = "Which environment the workspace is."
  type        = string

  validation {
    condition     = contains(["staging", "production"], var.environment)
    error_message = "There is no such environment."
  }
}

variable "issuer" {
  description = "Production's token issuer, its Auth0 tenant as \"https://<domain>/\". Staging's is pinned in main.tf."
  type        = string
  default     = null

  validation {
    condition     = (var.environment == "production") == (var.issuer != null)
    error_message = "Production needs its issuer, and only production takes one."
  }
  # The development tenant has test users, whose passwords the development organization can read.
  validation {
    condition = var.issuer == null ? true : (
      can(regex("^https://[^/]+/$", var.issuer)) && !contains(values(local.issuers), var.issuer)
    )
    error_message = "The issuer is \"https://<domain>/\" of a tenant that no other environment trusts."
  }
}

variable "database_instance_class" {
  description = "Size of each instance of the database. AWS advises the t classes against production: db.r8g.large."
  type        = string
  default     = "db.t4g.medium"
}

variable "database_multi_az" {
  description = "Adds a second instance of the database in another zone, ready to take over. It is billed as one more."
  type        = bool
  default     = false
}

variable "database_reader" {
  description = "Sends the application's queries to that second instance, which it adds if database_multi_az did not."
  type        = bool
  default     = false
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
