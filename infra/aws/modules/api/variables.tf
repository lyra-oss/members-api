variable "name" {
  description = "Name of the function and of its API."
  type        = string
  default     = "members-api"
}

variable "image_uri" {
  description = "The image of the application. On AWS it has to be in an ECR registry of the function's Region."
  type        = string
}

variable "commit" {
  description = "The commit the image was built from. The database is migrated to it before the function changes."
  type        = string

  validation {
    condition     = can(regex("^[0-9a-f]{40}$", var.commit))
    error_message = "A branch or a short hash can mean something else tomorrow: give the full hash of the commit."
  }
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

variable "database_instance_class" {
  description = "Size of the database. IAM logins take up to 1 GB of its memory, so a micro instance is too small."
  type        = string
  default     = "db.t4g.small"
}

variable "database_multi_az" {
  description = "Keeps a second copy of the database in another zone, ready to take over."
  type        = bool
  default     = false
}

variable "database_deletion_protection" {
  description = "Refuses to delete the database, and takes a last snapshot if that protection is lifted first."
  type        = bool
  default     = true
}
