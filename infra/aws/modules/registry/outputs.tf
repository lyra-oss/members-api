output "repository_url" {
  description = "Where to push the image: <registry>/<repository>, without a tag."
  value       = aws_ecr_repository.this.repository_url
}
