package com.project.dnd_companion.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import com.project.dnd_companion.config.IngestionProperties;

/** Runs against the real SRD PDF, without starting Spring. */
class SpellSplitterTest {

    private static List<Document> spells;

    @BeforeAll
    static void splitSrdSpells() {
        var reader = new SrdDocumentReader(new IngestionProperties("data/SRD_CC_v5.2.1.pdf", "unused"));
        var splitter = new SpellSplitter();
        List<Document> spellPages = reader.read().stream().filter(splitter::isSpellPage).toList();
        spells = splitter.split(spellPages);
    }

    @Test
    void findsEverySpellOfTheSrd() {
        assertThat(spells).hasSize(339);
    }

    @Test
    void cureWoundsIsItsOwnDocumentWithNameAndPage() {
        Document cureWounds = spells.stream()
                .filter(doc -> "Cure Wounds".equals(doc.getMetadata().get("spell")))
                .findFirst()
                .orElseThrow();

        assertThat(cureWounds.getMetadata())
                .containsEntry("page_number", 121)
                .containsEntry("section", "Spells > Cure Wounds")
                .containsEntry("spell_level", 1);
        assertThat(cureWounds.getText()).startsWith("Cure Wounds").doesNotContain("Mass Cure Wounds");
    }

    @Test
    void spellNamesAreNotAttributeLines() {
        assertThat(spells)
                .extracting(doc -> (String) doc.getMetadata().get("spell"))
                .noneMatch(name -> name.contains(":"));
    }
}
