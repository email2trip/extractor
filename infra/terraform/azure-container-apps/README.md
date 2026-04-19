# Deploy en Azure

## Qué crea

- Resource Group
- Virtual Network con dos subnets dedicadas
- Log Analytics Workspace
- Azure Container Apps Environment integrado a la VNet
- Azure Container App pública para la webapp Spring Boot
- User Assigned Managed Identity para leer secretos
- Azure Key Vault para secretos de runtime
- Azure Database for PostgreSQL Flexible Server `extractor` con acceso privado
- Private DNS Zone para PostgreSQL
- Action Group y alertas métricas opcionales
- Budget mensual del resource group con alertas

## Requisitos

- Terraform `1.14.8+`
- Azure CLI autenticado con una suscripción válida
- Docker
- 1Password CLI (`op`)

## Instrucciones para el deploy

### 1. Login en Azure y variables de sesión

Verificar que se está autenticado correctamente en Azure:

```shell
az account list
```

Obtener los valores

```shell
az account show --query '{subscriptionId:id, tenantId:tenantId}' -o json
```

Y exportarlos para Terraform

```shell
export ARM_SUBSCRIPTION_ID="<tu-subscription-id>"
export ARM_TENANT_ID="<tu-tenant-id>"
```

### 2. Registrar resource providers necesarios

Antes del primer deploy se recomienda registrar los namespaces que usa este stack:

```shell
az provider register --namespace Microsoft.App
az provider register --namespace Microsoft.OperationalInsights
az provider register --namespace Microsoft.Insights
az provider register --namespace Microsoft.Storage
az provider register --namespace Microsoft.Consumption
az provider register --namespace Microsoft.DBforPostgreSQL
az provider register --namespace Microsoft.Network
az provider register --namespace Microsoft.KeyVault
az provider register --namespace Microsoft.ManagedIdentity
```

Se recomienda verificar cada uno de ellos así:

```shell
az provider show --namespace Microsoft.App --query registrationState -o tsv
az provider show --namespace Microsoft.OperationalInsights --query registrationState -o tsv
az provider show --namespace Microsoft.Insights --query registrationState -o tsv
az provider show --namespace Microsoft.Storage --query registrationState -o tsv
az provider show --namespace Microsoft.Consumption --query registrationState -o tsv
az provider show --namespace Microsoft.DBforPostgreSQL --query registrationState -o tsv
az provider show --namespace Microsoft.Network --query registrationState -o tsv
az provider show --namespace Microsoft.KeyVault --query registrationState -o tsv
az provider show --namespace Microsoft.ManagedIdentity --query registrationState -o tsv
```
donde se espera a que devuelva `Registered`.

### 3. Secretos en Bóveda email2trip de 1Password

- bóveda: `email2trip`
- item: `dockerhub`
  - `username`
  - `pat`
- item: `ollama-cloud`
  - `api_key`

### 4. Build y push de la imagen privada a Docker Hub

Login en Docker Hub con el PAT (Personal Access Token):

```shell
docker login \
  --username "$(op read 'op://email2trip/dockerhub/username')" \
  --password-stdin <<<"$(op read 'op://email2trip/dockerhub/pat')"
```

Leer el username desde 1Password para reutilizarlo en los tags:

```shell
DOCKERHUB_USERNAME="$(op read 'op://email2trip/dockerhub/username')"
```

Build y push de la imagen privada compatible con Azure Container Apps:

```shell
docker buildx build \
  --platform linux/amd64 \
  -t "docker.io/${DOCKERHUB_USERNAME}/extractor-webapp:latest" \
  . \
  --push
```

Se recomeinda verificar que el tag publicado tenga al menos una variante `linux/amd64`:

```shell
docker buildx imagetools inspect "docker.io/${DOCKERHUB_USERNAME}/extractor-webapp:latest"
```

### 5. Inicializar variables de Terraform

```shell
cd infra/terraform/azure-container-apps
cp terraform.tfvars.example terraform.tfvars
```

Completar los valores:

- `subscription_id`
- `budget_contact_emails`
- `alert_contact_emails`

con lo indicado en el paso 1 y con un mail donde se desea recibir alertas.

Exportar los secretos de 1Password para Terraform:

```shell
export TF_VAR_registry_username="$DOCKERHUB_USERNAME"
export TF_VAR_registry_password="$(op read 'op://email2trip/dockerhub/pat')"
export TF_VAR_container_image="docker.io/${DOCKERHUB_USERNAME}/extractor-webapp:latest"
export TF_VAR_ollama_cloud_api_key="$(op read 'op://email2trip/ollama-cloud/api_key')"
```

La registración de usuarios se mantiene desactivada, según el siguiente valor por defecto:

- `app_auth_registration_enabled = false`

### 6. Inicializar Terraform con state local

```shell
terraform init -upgrade
```

### 7. Crear backend remoto para el state

Se utiliza Azure Blob Storage como backend remoto.

Primero se debe crear un resource group para el state:

```shell
az group create --name rg-tfstate-email2trip --location norwayeast
```

Después crear un storage account:

```shell
az storage account create \
  --name stemail2triptfstate \
  --resource-group rg-tfstate-email2trip \
  --location norwayeast \
  --sku Standard_LRS \
  --min-tls-version TLS1_2
```

Luego crear el container donde vive el state:

```shell
az storage container create \
  --name tfstate \
  --account-name stemail2triptfstate \
  --auth-mode login
```

Preparar la configuración del backend:

```shell
cp backend.azurerm.hcl.example backend.azurerm.hcl
```

Opcionalmente editar `backend.azurerm.hcl` si se desean cambiar alguno de los nombres que utilizarán los recursos.

Crear un archivo `backend_override.tf` con el siguiente contenido:

```hcl
terraform {
  backend "azurerm" {}
}
```

Reinicializar Terraform usando backend remoto:

```shell
terraform init -reconfigure -backend-config=backend.azurerm.hcl
```

### 8. Deploy

Validar el stack:

```shell
terraform validate
```

Generar el plan:

```shell
terraform plan -out=tfplan.apply
```

Realizar el deploy:

```shell
terraform apply tfplan.apply
```

Se debe obtener una salida como la siguiente:

```terminaloutput
Releasing state lock. This may take a few moments...

Apply complete! Resources: 25 added, 0 changed, 0 destroyed.

Outputs:

app_url = "https://email2trip-demo-webapp.kindocean-864953fa.norwayeast.azurecontainerapps.io"
budget_name = "email2trip-demo-budget"
container_app_name = "email2trip-demo-webapp"
key_vault_name = "kvemail2tripdemo2822ab"
postgres_server_fqdn = "email2trip-demo-2822ab-psql.postgres.database.azure.com"
postgres_server_name = "email2trip-demo-2822ab-psql"
resource_group_name = "email2trip-demo-rg"
virtual_network_name = "email2trip-demo-vnet"
```

## Instrucciones para destruir la infraestructura

```shell
terraform plan -destroy -out=tfplan.destroy
terraform apply tfplan.destroy
```
Se debe obtener una salida como la siguiente:

```terminaloutput
Apply complete! Resources: 0 added, 0 changed, 25 destroyed.
```

## Notas

- La imagen es privada en Docker Hub, así que Azure Container Apps necesita `registry_username` y `registry_password` válidos.

- Spring AI OpenAI necesita base URL y API key tanto en `spring.ai.openai.*` como en `spring.ai.openai.chat.*`. Se inyectan `spring.ai.openai.base-url` y `spring.ai.openai.api-key` a nivel general, no sólo en `spring.ai.openai.chat.*`.
- En deploy local con  `docker compose` se usa Ollama local. En Azure la app corre con `SPRING_AI_MODEL_CHAT=openai` y apunta a `Ollama Cloud` mediante su endpoint OpenAI-compatible.
- Como la app sólo usa chat, el resto de los tipos de modelo (`embedding`, `image`, `audio`, `moderation`) se fijan en `none` para evitar autoconfiguraciones OpenAI innecesarias en local.
