output "resource_group_name" {
  description = "Resource group that contains the Azure deployment."
  value       = azurerm_resource_group.this.name
}

output "container_app_name" {
  description = "Azure Container App name."
  value       = azurerm_container_app.webapp.name
}

output "app_url" {
  description = "Public HTTPS URL of the deployed app."
  value       = "https://${azurerm_container_app.webapp.ingress[0].fqdn}"
}

output "postgres_server_name" {
  description = "Azure Database for PostgreSQL Flexible Server name."
  value       = azurerm_postgresql_flexible_server.this.name
}

output "postgres_server_fqdn" {
  description = "Azure Database for PostgreSQL Flexible Server FQDN."
  value       = azurerm_postgresql_flexible_server.this.fqdn
}

output "budget_name" {
  description = "Cost budget name for the resource group. Null if disabled."
  value       = try(azapi_resource.budget[0].name, null)
}
