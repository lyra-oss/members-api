output "repository_url" {
  description = "Where to push the image: <registry>/<repository>, without a tag."
  value       = aws_ecr_repository.this.repository_url
}

output "push_role_arn" {
  description = "The role with which CI pushes the image."
  value       = aws_iam_role.push.arn
}

output "retire_role_arn" {
  description = "The role with which the retirement of a version deletes its images."
  value       = aws_iam_role.retire.arn
}
