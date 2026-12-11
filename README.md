# extractor - email2trip

Extracción de campos relevantes de reservas de viajes 

## Estructura

- `core`: pipeline de extracción que recibe un .EML y retorna los campos relevantes
(Stanford NLP)
- `server`: aplicación web que permite arrastrar un .EML, dispara el pipeline de core y permite ver los resultados
(Spring Boot + Spring Security)
- `client`: frontend web estático (Thymeleaf)
- `enricher`: repositorios de CSV en memoria para obtener más información a partir de un código de aeropuerto o de aerolínea
- `recommender`: recomendador de POIs para las ciudades destino del itinerario, usando un LLM local (Spring AI + Ollama + gemma4)
Por el momento solo recomienda nombres de POIs. Se intentó pedir además las coordenadas pero alucina.
- `api`: entidades del modelo compartidas por los módulos
- `common`: utilidades comunes como la lectura de un csv usada tanto para la creación de reglas NLP (`core`) y para los repositorios de CSV (`enricher`)

## Deploy

La aplicación requiere Java 27. La imagen Docker incluye Temurin 27 para compilar y ejecutar.

### Server (Dev)

Para hacer deploy la webapp es necesario ejecutar el módulo `server`:

```bash
./mvnw -pl server -am spring-boot:run
```

### Deploy Docker Local

Habilitar Docker Model Runner en **Docker Desktop → Settings → AI** o ejecutar `docker desktop enable model-runner`.

```bash
docker compose build --no-cache webapp
docker compose up --build
```

Compose descarga `ai/gemma4:e4b` con Docker Model Runner e inyecta la URL local y el nombre del modelo en la webapp. La aplicación usa la API compatible con OpenAI en modo JSON. En Mac con Apple Silicon, Model Runner usa Metal mediante llama.cpp.

Para detener la webapp:

```bash
docker compose down
```

Para destruir el volumen creado, usar el flag `-v`
Docker Model Runner conserva su propia caché de modelos.

```bash
docker compose down -v
```

### Deploy Azure Cloud

Para deploy en Azure no se usa el contenedor de Ollama. En ese entorno la app se configura con:

- `SPRING_AI_MODEL_CHAT=openai`
- endpoint OpenAI-compatible de `Ollama Cloud`
- `APP_AUTH_REGISTRATION_ENABLED=false`

El paso a paso utilizando Terraform se encuentra en `infra/terraform/azure-container-apps`

## Dependencias 

### Dependencias Core

- #### jsoup
  - https://jsoup.org
  - HTML -> Texto

- #### simple-java-mail
  - https://www.simplejavamail.org
  - .eml -> HTML

- #### stanford-corenlp
  - https://stanfordnlp.github.io/CoreNLP/
  - Pipeline
    - https://stanfordnlp.github.io/CoreNLP/pipeline.html
    - [X] Tokenization
    - [X] Sentence Splitting
    - [X] Parts Of Speech
    - [X] Lemmatization
    - [X] Named Entity Recognition
    - [X] SUTime
    - [X] Tokens Regex NER
    - [X] Tokens Regex

### Dependencias Server

- #### Spring Boot
  - https://spring.io/projects/spring-boot

- #### Spring Security
  - https://spring.io/projects/spring-security

- #### Spring Data JPA
  - https://spring.io/projects/spring-data-jpa

- #### PostgreSQL
  - https://www.postgresql.org/

- #### Flyway
  - https://flywaydb.org/

### Dependencias Recommender

- #### Spring AI
  - https://spring.io/projects/spring-ai
  - Se usa la versión 2.0.0-M3 (PRE) para lograr compatibilidad con Spring Boot 4

- #### Ollama
  - https://ollama.ai/

- #### gemma4:e4b
  - https://ai.google.dev/gemma/docs/core/model_card_4?hl=es-419

### APIs Externas

- #### MediaWiki API
  - https://www.mediawiki.org/wiki/API:Action_API
  - Para las imágenes de las ciudades destino en My Trips

- #### Nominatim API
  - https://nominatim.org/release-docs/develop/api/Overview/
  - Para obtener las coordenadas de los POIs de las recomendaciones a partir de un nombre, ciudad y país

## Tests Unitarios

### Archivos EML necesarios

Para copiar los archivos .eml necesarios del repositorio local DVC del dataset ejecutar el siguiente comando

```bash
dvc get ../dataset data/raw/flight_001.eml -o src/main/resources/mail/flight_001.eml
```

```bash
./mvnw clean package
```

### Test Ollama Local

Para ejecutar el test `TripRecommendationServiceIntegrationTest` directamente desde IntelliJ es necesario tener Ollama corriendo en la máquina local, escuchando en `http://localhost:11434`.

Instalación y preparación en macOS:

```bash
brew install ollama
ollama serve
```

En otra terminal:

```bash
ollama pull gemma4:e4b
```

Ahora al listar los modelos se debe ver en la salida

```bash
ollama list
```

La configuración del test requiere definir esta variable de entorno en la Run Configuration de IntelliJ:

```bash
RUN_OLLAMA_TESTS=true
```

## Swagger

Para acceder a la documentación autogenerada de la API web se puede acceder a la ruta `http://localhost:8080/swagger-ui/index.html#/`

## Notas

- Se realiza un "warmup" del pipeline NLP al inciar `server` para evitar que el primer procesamiento del usuario implique la inicialización del pipeline de Stanford NLP.
