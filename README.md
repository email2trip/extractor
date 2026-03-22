# extractor

Extracción de campos relevantes de reservas de viajes 

## Estructura

- `core`: pipeline de extracción que recibe un .EML y retorna los campos relevantes
(Stanford NLP)
- `server`: aplicación web que permite arrastrar un .EML, dispara el pipeline de core y permite ver los resultados
(Spring Boot)
- `client`: frontend web estático (Thymeleaf)
- `api`: entidades del modelo compartidas por los módulos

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

### Ejecución Core

Para copiar los archivos .eml necesarios del repositorio local DVC del dataset ejecutar el siguiente comando

```bash
dvc get ../dataset data/raw/flight_001.eml -o src/main/resources/mail/flight_001.eml
```

```bash
./mvnw clean package
```

## Aplicación Web

Para ejecutar la webapp es necesario ejecutar el módulo `server`:

```bash
./mvnw -pl server -am spring-boot:run
```

La webapp inicia por defecto en el puerto 8080:

- Web `http://localhost:8080/`
- API REST `http://localhost:8080/api/extractions`

## Web

1. Subir un archivo `.eml` en el formulario `Desde .eml`
2. Hacer click en el botón de extracción
3. El resultado aparece abajo en formato JSON

## API Rest

```bash
curl -X POST http://localhost:8080/api/extractions/eml \
  -F "file=@/ruta/al/mail.eml"
```

## Notas

- Se realiza un "warmup" del pipeline NLP al inciar `server` para evitar que el primer procesamiento del usuario implique la inicialización del pipeline de Stanford NLP.
