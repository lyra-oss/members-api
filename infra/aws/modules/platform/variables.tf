variable "name" {
  description = "Name of the API and of what belongs to it."
  type        = string
  default     = "members-api"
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

variable "database_reader" {
  description = "Adds a read replica, which answers the application's queries. The application then drops its cache."
  type        = bool
  default     = false
}

variable "database_deletion_protection" {
  description = "Refuses to delete the database, and takes a last snapshot if that protection is lifted first."
  type        = bool
  default     = true
}

variable "cache_node_type" {
  description = "Size of each of the cache's two nodes. What they hold expires within minutes: the smallest is enough."
  type        = string
  default     = "cache.t4g.micro"
}
