# Lambda only runs an image that is in an ECR registry of its own Region. The image of each release is pushed here, with
# the tag "sha-<commit>".
resource "aws_ecr_repository" "this" {
  name = var.name
  # A tag names one release for good, so the image that was tested is the one that runs.
  image_tag_mutability = "IMMUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

# An image with a tag is a release, and stays until its version is retired: a function whose image is gone stops
# working, and more than one version can run at once.
resource "aws_ecr_lifecycle_policy" "this" {
  repository = aws_ecr_repository.this.name
  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "Removes what has no tag"
      selection    = { tagStatus = "untagged", countType = "sinceImagePushed", countUnit = "days", countNumber = 14 }
      action       = { type = "expire" }
    }]
  })
}
