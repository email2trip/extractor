# extractor

Componente de Extracción TFI

### Dependencias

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

### Ejecución

Para copiar los archivos .eml necesarios del repositorio local DVC del dataset ejecutar el siguiente comando

```bash
dvc get ../dataset data/raw/flight_001.eml -o src/main/resources/mail/flight_001.eml
```

```bash
./mvnw clean package
```
