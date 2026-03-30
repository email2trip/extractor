# extractor

Extracción de campos relevantes de reservas de viajes 

## Estructura

- `core`: pipeline de extracción que recibe un .EML y retorna los campos relevantes
(Stanford NLP)
- `server`: aplicación web que permite arrastrar un .EML, dispara el pipeline de core y permite ver los resultados
(Spring Boot + Spring Security)
- `client`: frontend web estático (Thymeleaf)
- `enricher`: repositorios de CSV en memoria para obtener más información a partir de un código de aeropuerto o de aerolínea
- `recommender`: recomendador de POIs para las ciudades destino del itinerario, usando un LLM local (Spring AI + Ollama + qwen2.5:1.5b)
Por el momento solo recomienda nombres de POIs. Se intentó pedir además las coordenadas pero alucina.
- `api`: entidades del modelo compartidas por los módulos
- `common`: utilidades comunes como la lectura de un csv usada tanto para la creación de reglas NLP (`core`) y para los repositorios de CSV (`enricher`)

## Dependencias Core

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

## Dependencias Server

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

## Dependencias Recommender

- #### Spring AI
  - https://spring.io/projects/spring-ai
  - Se usa la versión 2.0.0-M3 (PRE) para lograr compatibilidad con Spring Boot 4

- #### Ollama
  - https://ollama.ai/

- #### qwen2.5:1.5b
  - https://github.com/QwenLM/Qwen2.5

## APIs Externas

- #### MediaWiki API
  - https://www.mediawiki.org/wiki/API:Action_API
  - Para las imágenes de las ciudades destino en My Trips

- #### Nominatim API
  - https://nominatim.org/release-docs/develop/api/Overview/
  - Para obtener las coordenadas de los POIs de las recomendaciones a partir de un nombre, ciudad y país

### Ejecución Core

Para copiar los archivos .eml necesarios del repositorio local DVC del dataset ejecutar el siguiente comando

```bash
dvc get ../dataset data/raw/flight_001.eml -o src/main/resources/mail/flight_001.eml
```

```bash
./mvnw clean package
```

### Docker

Para hacer deploy de la webapp es necesario ejecutar compose

```bash
docker compose up --build
```

Para detener la webapp:

```bash
docker compose down
```

Para destruir el volumen creado, usar el flag `-v`

```bash
docker compose down -v
```

Para obtener recomendaciones más rápido se recomienda la ejecución local de Ollama y qwen2.5:1.5b.
Si no cuenta con Ollama local se creará el contenedor de Docker necesario (pero usará sólo CPU y no GPU).
No es necesario descargar manualmente el modelo, la primera ejecución de docker-compose lo hará.

### Spring Boot

Para hacer deploy la webapp es necesario ejecutar el módulo `server`:

```bash
./mvnw -pl server -am spring-boot:run
```

## Notas

- Se realiza un "warmup" del pipeline NLP al inciar `server` para evitar que el primer procesamiento del usuario implique la inicialización del pipeline de Stanford NLP.

## Test JUnit de recomendaciones con Ollama local

Para ejecutar el test `TripRecommendationServiceIntegrationTest` directamente desde IntelliJ es necesario tener Ollama corriendo en la máquina local, escuchando en `http://localhost:11434`.

Instalación y preparación en macOS:

```bash
brew install ollama
ollama serve
```

En otra terminal:

```bash
ollama pull qwen2.5:1.5b
```

Ahora al listar los modelos debe obtener una salida como la siguiente:

```bash
ollama list
```

```terminaloutput
NAME            ID              SIZE      MODIFIED     
qwen2.5:1.5b    65ec06548149    986 MB    1 second ago
```

La configuración del test requiere definir esta variable de entorno en la Run Configuration de IntelliJ:

```bash
RUN_OLLAMA_TESTS=true
```
