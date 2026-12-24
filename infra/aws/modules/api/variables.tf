variable "name" {
  description = "Name of the function and of its API."
  type        = string
  default     = "members-api"
}

variable "image_uri" {
  description = "The image of the application. On AWS it has to be in an ECR registry of the function's Region."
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
