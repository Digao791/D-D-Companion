package com.project.dnd_companion.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import com.project.dnd_companion.config.IngestionProperties;

/** Runs against the real SRD PDF, without starting Spring. */
class SrdDocumentReaderTest {

    private static List<Document> pages;

    @BeforeAll
    static void readSrd() {
        var reader = new SrdDocumentReader(new IngestionProperties("data/SRD_CC_v5.2.1.pdf", "unused"));
        pages = reader.read();
    }

    @Test
    void readsOneDocumentPerPageWithItsPageNumber() {
        assertThat(pages).hasSize(364);
        assertThat(page(15).getMetadata()).containsEntry("page_number", 15);
    }

    @Test
    void tagsPagesWithEverySectionThatStartsOnThem() {
        assertThat((String) page(15).getMetadata().get("section"))
                .contains("Playing the Game > Combat > Cover")
                .contains("Playing the Game > Combat > Ranged Attacks");
    }

    @Test
    void leavesTheDocumentTitleOutOfTheSectionPath() {
        assertThat(pages)
                .extracting(doc -> String.valueOf(doc.getMetadata().get("section")))
                .noneMatch(section -> section.startsWith("System Reference Document"));
    }

    @Test
    void pagesWithoutABookmarkInheritThePreviousSection() {
        // The spell chapter has bookmarks only on its first page.
        assertThat(page(121).getMetadata()).containsEntry("section", "Spells > Spell Descriptions");
    }

    @Test
    void keepsColumnsApartAndJoinsHyphenatedWords() {
        assertThat(page(5).getText())
                .contains("help determine what happens")
                .doesNotContain("de-\n");
    }

    private static Document page(int number) {
        return pages.stream()
                .filter(doc -> Integer.valueOf(number).equals(doc.getMetadata().get("page_number")))
                .findFirst()
                .orElseThrow();
    }
}
