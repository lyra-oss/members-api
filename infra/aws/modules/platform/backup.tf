# Copies of the database that stay when the cluster is deleted, and longer than its own backups: one a day, for five
# weeks (AWS Backup).
resource "aws_backup_vault" "database" {
  name        = var.name
  kms_key_arn = aws_kms_key.database.arn
  # A database that may be deleted, as a test's, takes its copies with it.
  force_destroy = !var.database_deletion_protection
}

resource "aws_backup_plan" "database" {
  name = var.name

  rule {
    rule_name         = "daily"
    target_vault_name = aws_backup_vault.database.name
    schedule          = "cron(0 3 * * ? *)" # UTC.

    lifecycle {
      delete_after = 35
    }
  }
}

resource "aws_iam_role" "backup" {
  name = "${var.name}-backup"
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Action    = "sts:AssumeRole"
      Principal = { Service = "backup.amazonaws.com" }
    }]
  })
}

resource "aws_iam_role_policy_attachment" "backup" {
  role       = aws_iam_role.backup.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AWSBackupServiceRolePolicyForBackup"
}

resource "aws_backup_selection" "database" {
  name         = var.name
  plan_id      = aws_backup_plan.database.id
  iam_role_arn = aws_iam_role.backup.arn
  resources    = [aws_rds_cluster.this.arn]

  depends_on = [aws_iam_role_policy_attachment.backup]
}
