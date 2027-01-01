variable "name" {
  description = "Name of the API and of what belongs to it."
  type        = string
  default     = "members-api"
}

variable "database_instance_class" {
  description = "Size of each instance. The default is the smallest that Aurora takes, for all but production."
  type        = string
  default     = "db.t4g.medium"
}

variable "database_multi_az" {
  description = "Adds a second instance in another zone, ready to take over."
  type        = bool
  default     = false
}

variable "database_reader" {
  description = "Sends the application's queries to the second instance, adding it if there is none."
  type        = bool
  default     = false
}

variable "database_deletion_protection" {
  description = "Refuses to delete the database, and takes a last snapshot if that protection is lifted first."
  type        = bool
  default     = true
}
