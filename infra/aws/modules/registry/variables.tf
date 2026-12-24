variable "name" {
  description = "Name of the repository."
  type        = string
  default     = "members-api"
}

variable "kept_images" {
  description = "How many images to keep. A function whose image is gone stops working, so never fewer than two."
  type        = number
  default     = 10

  validation {
    condition     = var.kept_images >= 2
    error_message = "Keep at least the image that runs and the one that replaces it."
  }
}
