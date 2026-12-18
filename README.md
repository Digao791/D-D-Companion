# D&D Companion

D&D Companion is a Spring Boot application that answers D&D 5e (2024) rules questions in a terminal chat interface. It uses the 2024 D&D System Reference Document (SRD 5.2.1) as the answer source and returns citations with the document section and PDF page.

The application combines local vector search with a Groq-hosted chat model:

- PDF pages and section bookmarks are read locally.
- Spell pages are split into individual spell documents.
- Text is chunked and embedded with a local Transformers embedding model.
- The resulting JSON index is loaded from disk when it already exists.
- A Spring AI chat agent searches the local index and cites the returned excerpts.

## Features

- Interactive rules chat from the terminal
- Retrieval from the bundled SRD PDF
- Separate indexed documents for spell descriptions
- Section and page citations in agent answers
- A search-only console profile for inspecting similarity results
- Reuse of an existing local vector index

## Requirements

- Java 21
- Maven Wrapper (included)
- A Groq API key
- The bundled `data/SRD_CC_v5.2.1.pdf`

Internet access is required for Groq chat requests and the first Transformers model download. The embedding model cache is stored under `.cache/models`.

## Quick start

```bash
export GROQ_API_KEY="<your-api-key>"
./mvnw spring-boot:run
```

Enter a rules question at the prompt. Press Enter on an empty line or close standard input to exit.

The first run reads the PDF, creates an embedding index, and saves it to `data/srd-index.json`. Subsequent runs reuse that file.

```text
Ask the companion (enter to leave): What is cover?

...
```

## Search-only mode

To inspect the top retrieval results instead of invoking the chat agent:

```bash
export GROQ_API_KEY="<your-api-key>"
./mvnw spring-boot:run -Dspring-boot.run.profiles=search
```

Each result prints its similarity score, PDF page, and section.

## Documentation

- [Getting Started](docs/getting-started.md) - prerequisites, configuration, startup, and troubleshooting
- [Architecture](docs/architecture.md) - components, data flow, and runtime behavior
- [Engineering Reference](docs/engineering.md) - implementation locations and significant source constructs
