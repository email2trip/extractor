data "azurerm_client_config" "current" {}

locals {
  resource_prefix                = "${var.project_name}-${var.environment}"
  unique_suffix                  = substr(md5(var.subscription_id), 0, 6)
  resource_group_name            = "${local.resource_prefix}-rg"
  virtual_network_name           = "${local.resource_prefix}-vnet"
  container_apps_subnet_name     = "${local.resource_prefix}-aca-snet"
  postgres_subnet_name           = "${local.resource_prefix}-db-snet"
  postgres_private_dns_link_name = "${local.resource_prefix}-postgres-dns-link"
  log_analytics_name             = "${local.resource_prefix}-logs"
  container_app_env_name         = "${local.resource_prefix}-env"
  container_app_identity_name    = "${local.resource_prefix}-uami"
  container_app_name             = "${local.resource_prefix}-webapp"
  postgres_server_name           = substr("${local.resource_prefix}-${local.unique_suffix}-psql", 0, 63)
  budget_name                    = "${local.resource_prefix}-budget"
  action_group_name              = "${local.resource_prefix}-alerts"
  key_vault_name                 = substr(lower("kv${replace(replace(var.project_name, "-", ""), "_", "")}${replace(replace(var.environment, "-", ""), "_", "")}${local.unique_suffix}"), 0, 24)
  container_name                 = "webapp"
  postgres_ssl_jdbc_suffix       = "?sslmode=require"
  merged_tags                    = merge(var.tags, { environment = var.environment, project = var.project_name })
  effective_alert_contact_emails = length(var.alert_contact_emails) > 0 ? var.alert_contact_emails : var.budget_contact_emails
  spring_datasource_url          = "jdbc:postgresql://${azurerm_postgresql_flexible_server.this.fqdn}:5432/${azurerm_postgresql_flexible_server_database.this.name}${local.postgres_ssl_jdbc_suffix}"
  spring_datasource_username     = var.postgres_admin_username
  container_app_cpu_threshold    = 1500000000
  container_app_memory_threshold = 3221225472
  postgres_cpu_threshold         = 70
  postgres_storage_threshold     = 80
}

resource "azurerm_resource_group" "this" {
  name     = local.resource_group_name
  location = var.location
  tags     = local.merged_tags
}

resource "azurerm_virtual_network" "this" {
  name                = local.virtual_network_name
  location            = azurerm_resource_group.this.location
  resource_group_name = azurerm_resource_group.this.name
  address_space       = var.vnet_address_space
  tags                = local.merged_tags
}

resource "azurerm_subnet" "container_apps" {
  name                 = local.container_apps_subnet_name
  resource_group_name  = azurerm_resource_group.this.name
  virtual_network_name = azurerm_virtual_network.this.name
  address_prefixes     = var.container_apps_subnet_address_prefixes

  delegation {
    name = "container-apps-environment"

    service_delegation {
      name    = "Microsoft.App/environments"
      actions = ["Microsoft.Network/virtualNetworks/subnets/action"]
    }
  }
}

resource "azurerm_subnet" "postgres" {
  name                 = local.postgres_subnet_name
  resource_group_name  = azurerm_resource_group.this.name
  virtual_network_name = azurerm_virtual_network.this.name
  address_prefixes     = var.postgres_subnet_address_prefixes

  delegation {
    name = "postgres-flexible-server"

    service_delegation {
      name = "Microsoft.DBforPostgreSQL/flexibleServers"
      actions = [
        "Microsoft.Network/virtualNetworks/subnets/join/action",
      ]
    }
  }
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
  infrastructure_subnet_id   = azurerm_subnet.container_apps.id
  log_analytics_workspace_id = azurerm_log_analytics_workspace.this.id
  tags                       = local.merged_tags
}

resource "azurerm_user_assigned_identity" "container_app" {
  name                = local.container_app_identity_name
  location            = azurerm_resource_group.this.location
  resource_group_name = azurerm_resource_group.this.name
  tags                = local.merged_tags
}

resource "azurerm_key_vault" "this" {
  name                          = local.key_vault_name
  location                      = azurerm_resource_group.this.location
  resource_group_name           = azurerm_resource_group.this.name
  tenant_id                     = data.azurerm_client_config.current.tenant_id
  sku_name                      = "standard"
  soft_delete_retention_days    = 7
  purge_protection_enabled      = false
  public_network_access_enabled = true
  tags                          = local.merged_tags
}

resource "azurerm_key_vault_access_policy" "current_user" {
  key_vault_id = azurerm_key_vault.this.id
  tenant_id    = data.azurerm_client_config.current.tenant_id
  object_id    = data.azurerm_client_config.current.object_id

  secret_permissions = [
    "Get",
    "List",
    "Set",
    "Delete",
    "Purge",
    "Recover",
  ]
}

resource "azurerm_key_vault_access_policy" "container_app_identity" {
  key_vault_id = azurerm_key_vault.this.id
  tenant_id    = azurerm_user_assigned_identity.container_app.tenant_id
  object_id    = azurerm_user_assigned_identity.container_app.principal_id

  secret_permissions = [
    "Get",
    "List",
  ]
}

resource "random_password" "postgres_admin_password" {
  length           = 24
  special          = true
  override_special = "!@#%^*()-_=+[]{}"
}

resource "azurerm_key_vault_secret" "registry_password" {
  name         = "registry-password"
  value        = var.registry_password
  key_vault_id = azurerm_key_vault.this.id

  depends_on = [
    azurerm_key_vault_access_policy.current_user,
  ]
}

resource "azurerm_key_vault_secret" "postgres_password" {
  name         = "postgres-password"
  value        = random_password.postgres_admin_password.result
  key_vault_id = azurerm_key_vault.this.id

  depends_on = [
    azurerm_key_vault_access_policy.current_user,
  ]
}

resource "azurerm_key_vault_secret" "ollama_cloud_api_key" {
  name         = "ollama-cloud-api-key"
  value        = var.ollama_cloud_api_key
  key_vault_id = azurerm_key_vault.this.id

  depends_on = [
    azurerm_key_vault_access_policy.current_user,
  ]
}

resource "azurerm_private_dns_zone" "postgres" {
  name                = var.postgres_private_dns_zone_name
  resource_group_name = azurerm_resource_group.this.name
  tags                = local.merged_tags
}

resource "azurerm_private_dns_zone_virtual_network_link" "postgres" {
  name                  = local.postgres_private_dns_link_name
  resource_group_name   = azurerm_resource_group.this.name
  private_dns_zone_name = azurerm_private_dns_zone.postgres.name
  virtual_network_id    = azurerm_virtual_network.this.id
  tags                  = local.merged_tags
}

resource "azurerm_postgresql_flexible_server" "this" {
  name                          = local.postgres_server_name
  resource_group_name           = azurerm_resource_group.this.name
  location                      = azurerm_resource_group.this.location
  version                       = var.postgres_version
  delegated_subnet_id           = azurerm_subnet.postgres.id
  private_dns_zone_id           = azurerm_private_dns_zone.postgres.id
  administrator_login           = var.postgres_admin_username
  administrator_password        = random_password.postgres_admin_password.result
  public_network_access_enabled = false
  backup_retention_days         = 7
  geo_redundant_backup_enabled  = false
  sku_name                      = var.postgres_sku_name
  storage_mb                    = var.postgres_storage_mb
  zone                          = "1"
  tags                          = local.merged_tags

  maintenance_window {
    day_of_week  = 0
    start_hour   = 0
    start_minute = 0
  }

  lifecycle {
    ignore_changes = [
      zone,
    ]
  }

  depends_on = [
    azurerm_private_dns_zone_virtual_network_link.postgres,
  ]
}

resource "azurerm_postgresql_flexible_server_database" "this" {
  name      = var.postgres_database_name
  server_id = azurerm_postgresql_flexible_server.this.id
  charset   = "UTF8"
  collation = "en_US.utf8"
}

resource "azurerm_container_app" "webapp" {
  name                         = local.container_app_name
  container_app_environment_id = azurerm_container_app_environment.this.id
  resource_group_name          = azurerm_resource_group.this.name
  revision_mode                = "Single"
  workload_profile_name        = "Consumption"
  tags                         = local.merged_tags

  identity {
    type         = "UserAssigned"
    identity_ids = [azurerm_user_assigned_identity.container_app.id]
  }

  secret {
    name                = "registry-password"
    key_vault_secret_id = azurerm_key_vault_secret.registry_password.versionless_id
    identity            = azurerm_user_assigned_identity.container_app.id
  }

  secret {
    name                = "postgres-password"
    key_vault_secret_id = azurerm_key_vault_secret.postgres_password.versionless_id
    identity            = azurerm_user_assigned_identity.container_app.id
  }

  secret {
    name                = "ollama-cloud-api-key"
    key_vault_secret_id = azurerm_key_vault_secret.ollama_cloud_api_key.versionless_id
    identity            = azurerm_user_assigned_identity.container_app.id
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
    azurerm_key_vault_access_policy.container_app_identity,
    azurerm_key_vault_secret.registry_password,
    azurerm_key_vault_secret.postgres_password,
    azurerm_key_vault_secret.ollama_cloud_api_key,
    azurerm_postgresql_flexible_server.this,
  ]
}

resource "azurerm_monitor_action_group" "email" {
  count               = var.enable_metric_alerts && length(local.effective_alert_contact_emails) > 0 ? 1 : 0
  name                = local.action_group_name
  resource_group_name = azurerm_resource_group.this.name
  short_name          = "alerts"
  tags                = local.merged_tags

  dynamic "email_receiver" {
    for_each = local.effective_alert_contact_emails

    content {
      name                    = "email-${email_receiver.key}"
      email_address           = email_receiver.value
      use_common_alert_schema = true
    }
  }
}

resource "azurerm_monitor_metric_alert" "container_app_cpu_high" {
  count               = var.enable_metric_alerts && length(local.effective_alert_contact_emails) > 0 ? 1 : 0
  name                = "${local.resource_prefix}-webapp-cpu-high"
  resource_group_name = azurerm_resource_group.this.name
  scopes              = [azurerm_container_app.webapp.id]
  description         = "Alert when the container app CPU usage stays high."
  severity            = 2
  frequency           = "PT1M"
  window_size         = "PT5M"
  tags                = local.merged_tags

  criteria {
    metric_namespace = "Microsoft.App/containerapps"
    metric_name      = "UsageNanoCores"
    aggregation      = "Average"
    operator         = "GreaterThan"
    threshold        = local.container_app_cpu_threshold
  }

  action {
    action_group_id = azurerm_monitor_action_group.email[0].id
  }
}

resource "azurerm_monitor_metric_alert" "container_app_memory_high" {
  count               = var.enable_metric_alerts && length(local.effective_alert_contact_emails) > 0 ? 1 : 0
  name                = "${local.resource_prefix}-webapp-memory-high"
  resource_group_name = azurerm_resource_group.this.name
  scopes              = [azurerm_container_app.webapp.id]
  description         = "Alert when the container app memory working set stays high."
  severity            = 2
  frequency           = "PT1M"
  window_size         = "PT5M"
  tags                = local.merged_tags

  criteria {
    metric_namespace = "Microsoft.App/containerapps"
    metric_name      = "WorkingSetBytes"
    aggregation      = "Average"
    operator         = "GreaterThan"
    threshold        = local.container_app_memory_threshold
  }

  action {
    action_group_id = azurerm_monitor_action_group.email[0].id
  }
}

resource "azurerm_monitor_metric_alert" "postgres_cpu_high" {
  count               = var.enable_metric_alerts && length(local.effective_alert_contact_emails) > 0 ? 1 : 0
  name                = "${local.resource_prefix}-postgres-cpu-high"
  resource_group_name = azurerm_resource_group.this.name
  scopes              = [azurerm_postgresql_flexible_server.this.id]
  description         = "Alert when PostgreSQL CPU usage stays high."
  severity            = 2
  frequency           = "PT1M"
  window_size         = "PT5M"
  tags                = local.merged_tags

  criteria {
    metric_namespace = "Microsoft.DBforPostgreSQL/flexibleServers"
    metric_name      = "cpu_percent"
    aggregation      = "Average"
    operator         = "GreaterThan"
    threshold        = local.postgres_cpu_threshold
  }

  action {
    action_group_id = azurerm_monitor_action_group.email[0].id
  }
}

resource "azurerm_monitor_metric_alert" "postgres_storage_high" {
  count               = var.enable_metric_alerts && length(local.effective_alert_contact_emails) > 0 ? 1 : 0
  name                = "${local.resource_prefix}-postgres-storage-high"
  resource_group_name = azurerm_resource_group.this.name
  scopes              = [azurerm_postgresql_flexible_server.this.id]
  description         = "Alert when PostgreSQL storage consumption stays high."
  severity            = 2
  frequency           = "PT1M"
  window_size         = "PT5M"
  tags                = local.merged_tags

  criteria {
    metric_namespace = "Microsoft.DBforPostgreSQL/flexibleServers"
    metric_name      = "storage_percent"
    aggregation      = "Average"
    operator         = "GreaterThan"
    threshold        = local.postgres_storage_threshold
  }

  action {
    action_group_id = azurerm_monitor_action_group.email[0].id
  }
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
