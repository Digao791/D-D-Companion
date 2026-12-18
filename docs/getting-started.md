# 🚀 Getting Started

## Prerequisites

The project requires:

- Java 21
- A Groq API key
- Network access for Groq chat requests
- The first-run network access needed to download the local Transformers embedding model

The SRD PDF is included at `data/SRD_CC_v5.2.1.pdf`. Maven dependencies are managed through the Maven Wrapper.

## Configuration

The application reads `GROQ_API_KEY` for the OpenAI-compatible Groq endpoint. Set it in the shell where the application is started:

```bash
export GROQ_API_KEY="<your-api-key>"
```

The default configuration is in [`src/main/resources/application.yml`](../src/main/resources/application.yml):

| Property | Default | Purpose |
|---|---|---|
| `spring.ai.openai.base-url` | `https://api.groq.com/openai/v1` | Groq OpenAI-compatible API endpoint |
| `spring.ai.openai.chat.model` | `openai/gpt-oss-120b` | Chat model name |
| `spring.ai.model.embedding` | `transformers` | Embedding implementation |
| `spring.ai.embedding.transformer.cache.directory` | `.cache/models` | Local embedding model cache |
| `app.ingestion.srd-path` | `data/SRD_CC_v5.2.1.pdf` | Source PDF |
| `app.ingestion.index-path` | `data/srd-index.json` | Saved vector index |

The application is configured as non-web:

```yaml
spring:
  main:
    web-application-type: none
```

## Run the companion

```bash
export GROQ_API_KEY="<your-api-key>"
./mvnw spring-boot:run
```

On startup, `AgentConsole` checks whether `data/srd-index.json` exists. If it does not, the application:

1. Reads one document per non-empty PDF page.
2. Adds PDF outline section paths to page metadata.
3. Splits the spell chapter into one document per spell.
4. Creates 300-token chunks with 50-token overlap.
5. Embeds and saves the index.

Enter a question at the prompt. Press Enter on an empty line to leave.

## Run search-only mode

The `search` Spring profile replaces the chat console with a retrieval console:

```bash
export GROQ_API_KEY="<your-api-key>"
./mvnw spring-boot:run -Dspring-boot.run.profiles=search
```

Search mode returns up to four matching documents and prints their score, page number, and section. It does not call the chat model.

## Run tests

```bash
./mvnw test
```

The tests cover ingestion, PDF reading, spell splitting, and the search tool's result formatting.

## Troubleshooting

### `GROQ_API_KEY` is missing

Set the environment variable before starting Spring Boot. Do not commit the value to source control or configuration files.

### The SRD index is not created

Verify that `data/SRD_CC_v5.2.1.pdf` exists and that `app.ingestion.srd-path` is correct. A missing or unreadable PDF produces an ingestion exception.

### Stale search results

If `data/srd-index.json` exists, startup does not rebuild it. Remove the index to regenerate it only when the source PDF or ingestion logic has changed.

