package com.project.dnd_companion.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;

import com.project.dnd_companion.config.IngestionProperties;

class SrdIngestionServiceTest {

    @TempDir
    Path tempDir;

    private final SrdDocumentReader reader = mock(SrdDocumentReader.class);
    private final SimpleVectorStore vectorStore = mock(SimpleVectorStore.class);
    private final SpellSplitter spellSplitter = new SpellSplitter();
    private final SrdChunker chunker = new SrdChunker();

    private Path indexFile;
    private SrdIngestionService service;

    @BeforeEach
    void setUp() {
        indexFile = tempDir.resolve("srd-index.json");
        var properties = new IngestionProperties("unused.pdf", indexFile.toString());
        service = new SrdIngestionService(reader, chunker, vectorStore, properties, spellSplitter);
    }

    @Test
    void skipsIngestionWhenTheIndexAlreadyExists() throws IOException {
        Files.writeString(indexFile, "{}");

        int indexed = service.ingestIfMissing();

        assertThat(indexed).isZero();
        verifyNoInteractions(reader, vectorStore);
    }

    @Test
    void indexesAndSavesWhenTheIndexIsMissing() {
        when(reader.read()).thenReturn(List.of(rulesPage(), spellPage()));

        int indexed = service.ingestIfMissing();

        assertThat(indexed).isPositive();
        verify(vectorStore).save(indexFile.toFile());
    }

    @Test
    void splitsSpellPagesIntoOneDocumentPerSpell() {
        when(reader.read()).thenReturn(List.of(rulesPage(), spellPage()));

        service.ingest();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Document>> added = ArgumentCaptor.forClass(List.class);
        verify(vectorStore).add(added.capture());
        assertThat(added.getValue())
                .extracting(doc -> doc.getMetadata().get("section"))
                .containsExactlyInAnyOrder("Playing the Game > Combat > Cover",
                        "Spells > Light", "Spells > Mage Hand");
    }

    @Test
    void failsWithoutSavingWhenNothingWasRead() {
        when(reader.read()).thenReturn(List.of());

        assertThatThrownBy(() -> service.ingest())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no chunks");
        verify(vectorStore, never()).save(any(File.class));
    }

    private static Document rulesPage() {
        return page(15, "Playing the Game > Combat > Cover",
                "Cover\nWalls, trees, creatures, and other obstacles can provide cover during combat, "
                        + "making a target more difficult to harm.");
    }

    private static Document spellPage() {
        return page(144, "Spells > Spell Descriptions", """
                Light
                Evocation Cantrip (Bard, Cleric, Sorcerer, Wizard)
                Casting Time: Action
                You touch one Large or smaller object that isn't being worn or carried by someone else.
                Mage Hand
                Conjuration Cantrip (Bard, Sorcerer, Warlock, Wizard)
                Casting Time: Action
                A spectral, floating hand appears at a point you choose within range.""");
    }

    private static Document page(int number, String section, String text) {
        return new Document(text, new java.util.HashMap<>(Map.of(
                "page_number", number, "section", section, "file_name", "SRD_CC_v5.2.1.pdf")));
    }
}
