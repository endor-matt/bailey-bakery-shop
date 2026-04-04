variable "db_password" {
  description = "Database password"
  type        = string
  default     = "BakeryDB_Pr0d_2024!SuperSecret"
}

variable "stripe_key" {
  description = "Stripe API key"
  type        = string
  default     = "sk_live_51HxG8kLmN0pQrStUvWxYz_real_production_key_2024"
}

variable "jwt_secret" {
  description = "JWT signing secret"
  type        = string
  default     = "myJwtSecretKeyThatShouldNotBeHardcoded123456"
}

variable "ssl_min_protocol" {
  description = "Minimum TLS protocol version"
  type        = string
  default     = "TLSv1"
}

variable "enable_waf" {
  description = "Enable WAF protection"
  type        = bool
  default     = false
}

variable "enable_cloudtrail" {
  description = "Enable CloudTrail logging"
  type        = bool
  default     = false
}

variable "enable_encryption" {
  description = "Enable S3 encryption"
  type        = bool
  default     = false
}
