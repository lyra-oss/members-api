variable "name" {
  description = "Name of the API and of what belongs to it."
  type        = string
  default     = "members-api"
}

variable "database_deletion_protection" {
  description = "Refuses to delete the database."
  type        = bool
  default     = true
}
