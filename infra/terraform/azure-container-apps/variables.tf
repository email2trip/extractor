variable "subscription_id" {
  description = "Azure subscription ID used by the azurerm provider."
  type        = string
}

variable "location" {
  description = "Azure region for all resources."
  type        = string
  default     = "norwayeast"
}

variable "project_name" {
  description = "Base project name used in Azure resource names."
  type        = string
  default     = "extractor"
}

variable "environment" {
  description = "Environment suffix used in resource names."
  type        = string
  default     = "demo"
}

variable "vnet_address_space" {
  description = "Address space assigned to the virtual network that hosts Container Apps and PostgreSQL."
  type        = list(string)
  default     = ["10.42.0.0/16"]
}

variable "container_apps_subnet_address_prefixes" {
  description = "Dedicated subnet used by the Azure Container Apps environment."
  type        = list(string)
  default     = ["10.42.0.0/27"]
}

variable "postgres_subnet_address_prefixes" {
  description = "Dedicated delegated subnet used by PostgreSQL Flexible Server private access."
  type        = list(string)
  default     = ["10.42.0.32/27"]
}

variable "postgres_private_dns_zone_name" {
  description = "Private DNS zone linked to the VNet for PostgreSQL Flexible Server private access."
  type        = string
  default     = "private.postgres.database.azure.com"
}

variable "app_port" {
  description = "Internal HTTP port exposed by the Spring Boot container."
  type        = number
  default     = 8080
}

variable "container_image" {
  description = "Private Docker Hub image used by Azure Container Apps, for example docker.io/<user>/extractor-webapp:latest."
  type        = string
}

variable "registry_server" {
  description = "Container registry login server used by Azure Container Apps."
  type        = string
  default     = "docker.io"
}

variable "registry_username" {
  description = "Registry username used to authenticate image pulls."
  type        = string
}

variable "registry_password" {
  description = "Registry password or access token used to authenticate image pulls."
  type        = string
  sensitive   = true
}

variable "postgres_admin_username" {
  description = "Administrator username for Azure Database for PostgreSQL Flexible Server."
  type        = string
  default     = "extractoradmin"
}

variable "postgres_database_name" {
  description = "Application database created inside PostgreSQL."
  type        = string
  default     = "extractor"
}

variable "postgres_sku_name" {
  description = "SKU name for PostgreSQL Flexible Server."
  type        = string
  default     = "B_Standard_B1ms"
}

variable "postgres_storage_mb" {
  description = "Storage size in MB for PostgreSQL Flexible Server."
  type        = number
  default     = 32768
}

variable "postgres_version" {
  description = "Major PostgreSQL version."
  type        = string
  default     = "16"
}

variable "app_cpu" {
  description = "CPU allocated to the container app."
  type        = number
  default     = 2
}

variable "app_memory" {
  description = "Memory allocated to the container app."
  type        = string
  default     = "4Gi"
}

variable "min_replicas" {
  description = "Minimum replica count for the container app."
  type        = number
  default     = 1
}

variable "max_replicas" {
  description = "Maximum replica count for the container app."
  type        = number
  default     = 1
}

variable "app_auth_registration_enabled" {
  description = "Whether public self-registration is enabled in the deployed app."
  type        = bool
  default     = false
}

variable "ollama_cloud_api_key" {
  description = "API key used to call Ollama Cloud through its OpenAI-compatible endpoint."
  type        = string
  sensitive   = true
}

variable "ollama_cloud_model" {
  description = "Ollama Cloud model identifier used by the recommender."
  type        = string
}

variable "ollama_cloud_base_url" {
  description = "OpenAI-compatible base URL for Ollama Cloud."
  type        = string
  default     = "https://ollama.com"
}

variable "ollama_cloud_temperature" {
  description = "Sampling temperature used for Ollama Cloud requests."
  type        = number
  default     = 0.2
}

variable "enable_budget" {
  description = "Create a cost budget for the resource group."
  type        = bool
  default     = true
}

variable "budget_amount" {
  description = "Monthly budget amount for the resource group, in the billing currency of the subscription."
  type        = number
  default     = 10
}

variable "budget_contact_emails" {
  description = "Email addresses that receive budget alerts."
  type        = list(string)
  default     = []
}

variable "enable_metric_alerts" {
  description = "Create Azure Monitor metric alerts for the container app and PostgreSQL."
  type        = bool
  default     = true
}

variable "alert_contact_emails" {
  description = "Email addresses that receive Azure Monitor metric alerts. Defaults to budget_contact_emails when omitted."
  type        = list(string)
  default     = []
}

variable "tags" {
  description = "Azure tags applied to all resources."
  type        = map(string)
  default = {
    managed-by = "terraform"
  }
}
