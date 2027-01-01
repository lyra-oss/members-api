variable "name" {
  description = "Start of the names of what a live version has: the function of \"v0\" is \"<name>-v0\"."
  type        = string
  default     = "members-api"
}

variable "major" {
  description = "The live version, as the first part of its path: \"v0\"."
  type        = string

  validation {
    condition     = can(regex("^v[0-9]+$", var.major))
    error_message = "A live version is \"v\" and its major version, as in its path."
  }
}

variable "image_uri" {
  description = "The image of the application. On AWS it has to be in an ECR registry of the function's Region."
  type        = string
}

variable "release" {
  description = "The version of the release, such as \"0.1.0\" or \"0.1.0-RC1\". Its tag is \"v\" and this."
  type        = string

  validation {
    condition = (
      can(regex("^[0-9]+\\.[0-9]+\\.[0-9]+(-RC[0-9]+)?$", var.release))
      && startswith("v${var.release}", "${var.major}.")
    )
    error_message = "A release is X.Y.Z or X.Y.Z-RCn, and X is the major version of the live version."
  }
}

variable "commit" {
  description = "The commit of the release. The database is migrated to it before the function changes."
  type        = string

  validation {
    condition     = can(regex("^[0-9a-f]{40}$", var.commit))
    error_message = "A branch or a short hash can mean something else tomorrow: give the full hash of the commit."
  }
}

variable "network" {
  description = "The platform's output \"network\"."
  type        = object({ subnet_ids = list(string), security_group_id = string })
}

variable "database" {
  description = "The platform's output \"database\"."
  type        = object({ url = string, reader_url = optional(string), user = string, connect_arns = list(string) })
}

variable "cache" {
  description = "The platform's output \"cache\"."
  type        = object({ url = string, name = string, user = string, connect_arns = list(string) })
}

variable "gateway" {
  description = "The platform's output \"gateway\"."
  type        = object({ id = string, execution_arn = string })
}

variable "migrations_project" {
  description = "The platform's output \"migrations_project\"."
  type        = string
}

variable "architecture" {
  description = "Processor architecture the image was built for."
  type        = string
  default     = "arm64"
}

variable "memory_size" {
  description = "Memory of the function, in MB. Lambda gives it processor time in the same proportion."
  type        = number
  default     = 1024
}

variable "environment" {
  description = "What the deployment sets of the application's configuration: its database and token issuer."
  type        = map(string)
  default     = {}
  sensitive   = true
}
