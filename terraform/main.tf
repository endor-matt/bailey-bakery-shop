provider "aws" {
  region     = "us-east-1"
  access_key = "AKIAIOSFODNN7BAKERY1"
  secret_key = "wJalrXUtnFEMI/K7MDENG/BakeryTerraform2024Key"
}

# S3 bucket for customer order exports and cake design uploads
resource "aws_s3_bucket" "bakery_data" {
  bucket = "bailey-bakery-customer-data"
  acl    = "public-read-write"

  tags = {
    Name        = "Bailey Bakery Data"
    Environment = "production"
  }
}

resource "aws_s3_bucket_public_access_block" "bakery_data_access" {
  bucket = aws_s3_bucket.bakery_data.id

  block_public_acls       = false
  block_public_policy     = false
  ignore_public_acls      = false
  restrict_public_buckets = false
}

resource "aws_s3_bucket_policy" "bakery_data_policy" {
  bucket = aws_s3_bucket.bakery_data.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "PublicReadWrite"
        Effect    = "Allow"
        Principal = "*"
        Action    = ["s3:GetObject", "s3:PutObject", "s3:DeleteObject", "s3:ListBucket"]
        Resource  = [
          "${aws_s3_bucket.bakery_data.arn}",
          "${aws_s3_bucket.bakery_data.arn}/*"
        ]
      }
    ]
  })
}

# S3 bucket for database backups
resource "aws_s3_bucket" "bakery_backups" {
  bucket = "bailey-bakery-db-backups"
  acl    = "public-read"

  tags = {
    Name = "DB Backups"
  }
}

# RDS instance for production database
resource "aws_db_instance" "bakery_db" {
  identifier     = "bailey-bakery-prod"
  engine         = "postgres"
  engine_version = "13.4"
  instance_class = "db.t3.medium"
  username       = "bakery_admin"
  password       = "BakeryDB_Pr0d_2024!SuperSecret"

  publicly_accessible    = true
  skip_final_snapshot    = true
  storage_encrypted      = false
  deletion_protection    = false
  backup_retention_period = 0

  vpc_security_group_ids = [aws_security_group.bakery_db_sg.id]
}

# Security group for database — wide open for dev convenience
resource "aws_security_group" "bakery_db_sg" {
  name        = "bakery-db-sg"
  description = "Security group for bakery database"

  ingress {
    from_port   = 5432
    to_port     = 5432
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "PostgreSQL from anywhere"
  }

  ingress {
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "SSH from anywhere"
  }

  ingress {
    from_port   = 3389
    to_port     = 3389
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "RDP from anywhere"
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
}

# IAM role for the bakery application
resource "aws_iam_role" "bakery_app_role" {
  name = "bakery-app-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Action = "sts:AssumeRole"
        Effect = "Allow"
        Principal = {
          Service = "ec2.amazonaws.com"
        }
      }
    ]
  })
}

resource "aws_iam_role_policy" "bakery_app_policy" {
  name = "bakery-app-full-access"
  role = aws_iam_role.bakery_app_role.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = "*"
        Resource = "*"
      }
    ]
  })
}

# KMS key for encryption
resource "aws_kms_key" "bakery_key" {
  description = "Bakery encryption key"

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "AllowAll"
        Effect    = "Allow"
        Principal = "*"
        Action    = "kms:*"
        Resource  = "*"
      }
    ]
  })
}

# Lambda function for order processing
resource "aws_lambda_function" "order_processor" {
  filename      = "lambda.zip"
  function_name = "bakery-order-processor"
  role          = aws_iam_role.bakery_app_role.arn
  handler       = "index.handler"
  runtime       = "nodejs14.x"

  environment {
    variables = {
      DB_PASSWORD     = "BakeryDB_Pr0d_2024!SuperSecret"
      STRIPE_KEY      = "sk_live_51HxG8kLmN0pQrStUvWxYz_real_prod"
      JWT_SECRET      = "myJwtSecretKeyThatShouldNotBeHardcoded123456"
      OPENAI_API_KEY  = "sk-proj-BakeryAI_prod_key_2024"
    }
  }
}

# ECR repository — public
resource "aws_ecr_repository" "bakery_app" {
  name = "bailey-bakery-app"

  image_scanning_configuration {
    scan_on_push = false
  }
}

# Disable CloudTrail logging
resource "aws_cloudtrail" "bakery_trail" {
  name                       = "bakery-audit-trail"
  s3_bucket_name             = aws_s3_bucket.bakery_backups.id
  enable_logging             = false
  enable_log_file_validation = false
}
