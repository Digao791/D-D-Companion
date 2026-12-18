# ⚙️ Engineering Reference

This document describes the implemented components and extension points in the current repository.

## Entry point

[`DndCompanionApplication.java`](../src/main/java/com/project/dnd_companion/DndCompanionApplication.java) is a standard Spring Boot entry point:

```java
@SpringBootApplication
@ConfigurationPropertiesScan
public class DndCompanionApplication {
    public static void main(String[] args) {
        SpringApplication.run(DndCompanionApplication.class, args);
    }
}
```

`@ConfigurationPropertiesScan` discovers `IngestionProperties`, which binds `app.ingestion.srd-path` and `app.ingestion.index-path` from `application.yml`.

## PDF ingestion

`SrdDocumentReader` loads the PDF with PDFBox, extracts one text document for each non-empty page, and joins line breaks that split hyphenated words. It also traverses the PDF outline to map bookmarks to pages.

```java
List<Document> pages = reader.read();
```

For a page with a bookmark, every outline path starting on that page is joined into a metadata string. Other pages inherit the latest previous section. The PDF title itself is excluded from the resulting section path.

The test suite verifies that PDF page 15 contains both `Playing the Game > Combat > Cover` and `Playing the Game > Combat > Ranged Attacks`, and that the spell section is inherited on later spell pages.

## Spell documents

The SRD spells do not have individual PDF outline entries. `SpellSplitter` detects pages whose section begins with `Spells > Spell Descriptions`, finds lines followed by a recognized spell header, and creates a document beginning at each spell name.

```java
spells.add(toSpell(
    lines.subList(start, end),
    spellPages.getFirst()));
```

Each produced document receives:

| Metadata | Value |
|---|---|
| `page_number` | PDF page containing the spell name |
| `file_name` | Source PDF file name |
| `section` | `Spells > <spell name>` |
| `spell` | Spell name |
| `spell_level` | Numeric level, with cantrips represented as `0` |

This produces better-cited individual documents for spells instead of treating a whole spell chapter page as one document.

## Chunking and persistence

`SrdChunker` uses Spring AI's `TokenTextSplitter` with:

- 300 tokens per chunk
- 50 tokens of overlap
- 200 characters minimum per chunk
- 20 characters minimum to embed

`SrdIngestionService` coordinates the pipeline:

```java
List<Document> pages = reader.read();
documents.addAll(pages.stream()
        .filter(page -> !spellSplitter.isSpellPage(page))
        .toList());
documents.addAll(spellSplitter.split(
        pages.stream().filter(spellSplitter::isSpellPage).toList()));
List<Document> chunks = chunker.split(documents);
vectorStore.add(chunks);
vectorStore.save(new File(properties.indexPath()));
```

If the index file exists, `ingestIfMissing()` skips reading and embedding the PDF. If ingestion produces no chunks, it throws `IllegalStateException` before saving an index.

## Vector search

`SrdSearchService` uses Spring AI's `SearchRequest` with a fixed `topK` of four:

```java
SearchRequest request = SearchRequest.builder()
    .query(question)
    .topK(TOP_K)
    .build();
```

The returned documents retain metadata from ingestion. The search-only console prints each result's score, page, and section.

## Chat agent and tool calls

`CompanionAgent` creates a `ChatClient` with:

- `companion-system.md` as the default system prompt
- `RulesBookTools` as a default Spring AI tool

The system prompt requires rules queries to call `searchRulesBook`, prohibits answers unsupported by returned excerpts, requires `(Section, p. N)` citations, and requests a short answer in the user's language.

`RulesBookTools.searchRulesBook()` wraps documents in an excerpt element:

```xml
<excerpt section="Spells > Cure Wounds" page="121">
...
</excerpt>
```

The tool returns `NO_RESULTS` when similarity search finds no documents. Tests verify both formatted excerpts and the empty-result marker.

## Console behavior

`AgentConsole` is active in every profile except `search`. It starts ingestion, then repeatedly reads a line from standard input.

An empty line exits the loop. `SearchConsole` is active in the `search` profile and prints similarity results without invoking `CompanionAgent`.

## Testing

The Maven test suite includes:

- `SrdDocumentReaderTest`: real-PDF page count, bookmarks, hyphen joining, and section inheritance
- `SpellSplitterTest`: spell page detection and spell document splitting
- `SrdIngestionServiceTest`: index reuse, saving, spell handling, and empty-ingestion failure
- `RulesBookToolsTest`: citation formatting and `NO_RESULTS`

Tests can be run with:

```bash
./mvnw test
```
