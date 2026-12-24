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

resource "aws_ecr_lifecycle_policy" "this" {
  repository = aws_ecr_repository.this.name
  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "Keeps the releases there is a way back to"
      selection    = { tagStatus = "any", countType = "imageCountMoreThan", countNumber = var.kept_images }
      action       = { type = "expire" }
    }]
  })
}
