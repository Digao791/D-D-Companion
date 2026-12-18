# 🏗️ Architecture

D&D Companion is a non-web Spring Boot application with a terminal entry point. It stores SRD embeddings locally and delegates answer generation to Groq through Spring AI.

```mermaid
flowchart LR
    PDF["SRD PDF"]
    Reader["SrdDocumentReader"]
    Spell["SpellSplitter"]
    Chunker["SrdChunker"]
    Store["SimpleVectorStore"]
    Index["srd-index.json"]
    Search["SrdSearchService"]
    Tools["RulesBookTools"]
    Agent["CompanionAgent"]
    Groq["Groq chat model"]
    Console["AgentConsole"]

    PDF --> Reader
    Reader --> Spell
    Spell --> Chunker
    Chunker -->|"embed and save"| Store
    Store --> Index
    Index -->|"load on startup"| Store
    Console -->|"ingest if missing"| Spell
    Console -->|"ask"| Agent
    Agent -->|"tool call"| Tools
    Tools --> Search
    Search -->|"top 4 matches"| Store
    Agent -->|"prompt"| Groq
    Groq -->|"answer"| Agent
```

## Components

| Component | Responsibility |
|---|---|
| `DndCompanionApplication` | Starts Spring Boot and enables configuration-properties scanning. |
| `AgentConsole` | Runs the interactive chat loop in the default profile. |
| `SearchConsole` | Runs retrieval-only commands in the `search` profile. |
| `SrdDocumentReader` | Extracts PDF pages and attaches PDF outline section paths. |
| `SpellSplitter` | Separates spell chapter pages into one document per spell. |
| `SrdChunker` | Splits documents into overlapping token chunks. |
| `SrdIngestionService` | Coordinates index creation and avoids re-ingestion after an index exists. |
| `VectorStoreConfig` | Builds `SimpleVectorStore` and loads or creates the JSON-backed index. |
| `SrdSearchService` | Executes the top-K vector similarity search. |
| `RulesBookTools` | Exposes the search as a Spring AI tool and formats citations. |
| `CompanionAgent` | Loads the system prompt and invokes the chat model with rules tools. |

## Runtime data flow

At startup, `AgentConsole` calls `ingestIfMissing()`. The method returns immediately when `data/srd-index.json` exists. Otherwise, the ingestion service:

1. Reads PDF pages and their PDF outline metadata.
2. Sends non-spell pages directly to the chunker.
3. Sends spell pages through `SpellSplitter`, producing individual spell documents.
4. Adds overlapping chunks to `SimpleVectorStore`.
5. Saves the vector store to the configured JSON path.

For a chat request, `CompanionAgent` sends the question and system prompt to Groq. The prompt requires the model to call `searchRulesBook` before answering rules questions. The tool returns up to four matching documents as `<excerpt>` elements containing the section and page metadata. The model must answer only from those excerpts and include `(Section, p. N)` citations.

## Profiles

The default profile activates `AgentConsole` because `AgentConsole` is excluded from the `search` profile. The `search` profile activates `SearchConsole` instead.

Both profiles run ingestion before starting their console loop. Search mode does not call Groq.

## Persistence and external dependencies

- The vector index is persisted in JSON at `app.ingestion.index-path`.
- PDF parsing uses Apache PDFBox through Spring AI's PDF document reader dependency.
- Embeddings use the local Transformers model configured in `application.yml`.
- Chat generation uses the Groq OpenAI-compatible endpoint.
- The embedding model cache is stored under `.cache/models`.

