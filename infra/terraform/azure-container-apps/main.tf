locals {
  resource_prefix            = "${var.project_name}-${var.environment}"
  unique_suffix              = substr(md5(var.subscription_id), 0, 6)
  resource_group_name        = "${local.resource_prefix}-rg"
  log_analytics_name         = "${local.resource_prefix}-logs"
  container_app_env_name     = "${local.resource_prefix}-env"
  container_app_name         = "${local.resource_prefix}-webapp"
  postgres_server_name       = substr("${local.resource_prefix}-${local.unique_suffix}-psql", 0, 63)
  postgres_firewall_rule     = "${local.resource_prefix}-azure-services"
  budget_name                = "${local.resource_prefix}-budget"
  container_name             = "webapp"
  postgres_ssl_jdbc_suffix   = "?sslmode=require"
  merged_tags                = merge(var.tags, { environment = var.environment, project = var.project_name })
  spring_datasource_url      = "jdbc:postgresql://${azurerm_postgresql_flexible_server.this.fqdn}:5432/${azurerm_postgresql_flexible_server_database.this.name}${local.postgres_ssl_jdbc_suffix}"
  spring_datasource_username = var.postgres_admin_username
}

resource "azurerm_resource_group" "this" {
  name     = local.resource_group_name
  location = var.location
  tags     = local.merged_tags
}

resource "azurerm_log_analytics_workspace" "this" {
  name                = local.log_analytics_name
  location            = azurerm_resource_group.this.location
  resource_group_name = azurerm_resource_group.this.name
  sku                 = "PerGB2018"
  retention_in_days   = 30
  tags                = local.merged_tags
}

resource "azurerm_container_app_environment" "this" {
  name                       = local.container_app_env_name
  location                   = azurerm_resource_group.this.location
  resource_group_name        = azurerm_resource_group.this.name
  log_analytics_workspace_id = azurerm_log_analytics_workspace.this.id
  tags                       = local.merged_tags
}

resource "random_password" "postgres_admin_password" {
  length           = 24
  special          = true
  override_special = "!@#%^*()-_=+[]{}"
}

resource "azurerm_postgresql_flexible_server" "this" {
  name                   = local.postgres_server_name
  resource_group_name    = azurerm_resource_group.this.name
  location               = azurerm_resource_group.this.location
  version                = var.postgres_version
  delegated_subnet_id    = null
  private_dns_zone_id    = null
  administrator_login    = var.postgres_admin_username
  administrator_password = random_password.postgres_admin_password.result
  public_network_access_enabled = true
  backup_retention_days  = 7
  geo_redundant_backup_enabled = false
  sku_name               = var.postgres_sku_name
  storage_mb             = var.postgres_storage_mb
  zone                   = "1"
  tags                   = local.merged_tags
}

resource "azurerm_postgresql_flexible_server_database" "this" {
  name      = var.postgres_database_name
  server_id = azurerm_postgresql_flexible_server.this.id
  charset   = "UTF8"
  collation = "en_US.utf8"
}

resource "azurerm_postgresql_flexible_server_firewall_rule" "allow_azure_services" {
  name             = local.postgres_firewall_rule
  server_id        = azurerm_postgresql_flexible_server.this.id
  start_ip_address = "0.0.0.0"
  end_ip_address   = "0.0.0.0"
}

resource "azurerm_container_app" "webapp" {
  name                         = local.container_app_name
  container_app_environment_id = azurerm_container_app_environment.this.id
  resource_group_name          = azurerm_resource_group.this.name
  revision_mode                = "Single"
  tags                         = local.merged_tags

  secret {
    name  = "registry-password"
    value = var.registry_password
  }

  secret {
    name  = "postgres-password"
    value = random_password.postgres_admin_password.result
  }

  secret {
    name  = "ollama-cloud-api-key"
    value = var.ollama_cloud_api_key
  }

  registry {
    server               = var.registry_server
    username             = var.registry_username
    password_secret_name = "registry-password"
  }

  ingress {
    allow_insecure_connections = false
    external_enabled           = true
    target_port                = var.app_port
    transport                  = "auto"

    traffic_weight {
      latest_revision = true
      percentage      = 100
    }
  }

  template {
    min_replicas = var.min_replicas
    max_replicas = var.max_replicas

    container {
      name   = local.container_name
      image  = var.container_image
      cpu    = var.app_cpu
      memory = var.app_memory

      env {
        name  = "APP_PORT"
        value = tostring(var.app_port)
      }

      env {
        name  = "APP_AUTH_REGISTRATION_ENABLED"
        value = tostring(var.app_auth_registration_enabled)
      }

      env {
        name  = "SPRING_AI_MODEL_CHAT"
        value = "openai"
      }

      env {
        name  = "SPRING_AI_MODEL_EMBEDDING"
        value = "none"
      }

      env {
        name  = "SPRING_AI_MODEL_IMAGE"
        value = "none"
      }

      env {
        name  = "SPRING_AI_MODEL_AUDIO_SPEECH"
        value = "none"
      }

      env {
        name  = "SPRING_AI_MODEL_AUDIO_TRANSCRIPTION"
        value = "none"
      }

      env {
        name  = "SPRING_AI_MODEL_MODERATION"
        value = "none"
      }

      env {
        name  = "SPRING_DATASOURCE_URL"
        value = local.spring_datasource_url
      }

      env {
        name  = "SPRING_DATASOURCE_USERNAME"
        value = local.spring_datasource_username
      }

      env {
        name        = "SPRING_DATASOURCE_PASSWORD"
        secret_name = "postgres-password"
      }

      env {
        name  = "SPRING_FLYWAY_URL"
        value = local.spring_datasource_url
      }

      env {
        name  = "SPRING_FLYWAY_USER"
        value = local.spring_datasource_username
      }

      env {
        name        = "SPRING_FLYWAY_PASSWORD"
        secret_name = "postgres-password"
      }

      env {
        name  = "SPRING_AI_OPENAI_BASE_URL"
        value = var.ollama_cloud_base_url
      }

      env {
        name        = "SPRING_AI_OPENAI_API_KEY"
        secret_name = "ollama-cloud-api-key"
      }

      env {
        name  = "SPRING_AI_OPENAI_CHAT_BASE_URL"
        value = var.ollama_cloud_base_url
      }

      env {
        name        = "SPRING_AI_OPENAI_CHAT_API_KEY"
        secret_name = "ollama-cloud-api-key"
      }

      env {
        name  = "SPRING_AI_OPENAI_CHAT_OPTIONS_MODEL"
        value = var.ollama_cloud_model
      }

      env {
        name  = "SPRING_AI_OPENAI_CHAT_OPTIONS_TEMPERATURE"
        value = tostring(var.ollama_cloud_temperature)
      }

      env {
        name  = "GEOCODING_NOMINATIM_BASE_URL"
        value = "https://nominatim.openstreetmap.org"
      }

      env {
        name  = "GEOCODING_NOMINATIM_USER_AGENT"
        value = "email2trip/1.0"
      }

      env {
        name  = "GEOCODING_NOMINATIM_MAX_RESULTS"
        value = "1"
      }

      env {
        name  = "GEOCODING_NOMINATIM_MIN_REQUEST_INTERVAL"
        value = "PT1S"
      }
    }
  }

  depends_on = [
    azurerm_postgresql_flexible_server_firewall_rule.allow_azure_services
  ]
}

resource "azapi_resource" "budget" {
  count     = var.enable_budget ? 1 : 0
  type      = "Microsoft.Consumption/budgets@2021-10-01"
  name      = local.budget_name
  parent_id = azurerm_resource_group.this.id

  body = {
    properties = {
      amount    = var.budget_amount
      category  = "Cost"
      timeGrain = "Monthly"
      timePeriod = {
        startDate = formatdate("YYYY-MM-01'T'00:00:00'Z'", timestamp())
      }
      notifications = {
        actual100 = {
          enabled       = true
          operator      = "GreaterThanOrEqualTo"
          threshold     = 100
          thresholdType = "Actual"
          contactEmails = var.budget_contact_emails
          contactRoles  = ["Owner"]
        }
        forecast100 = {
          enabled       = true
          operator      = "GreaterThanOrEqualTo"
          threshold     = 100
          thresholdType = "Forecasted"
          contactEmails = var.budget_contact_emails
          contactRoles  = ["Owner"]
        }
      }
    }
  }
}
