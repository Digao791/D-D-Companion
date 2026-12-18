package com.project.dnd_companion.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import com.project.dnd_companion.search.SrdSearchService;

class RulesBookToolsTest {

    private final SrdSearchService search = mock(SrdSearchService.class);
    private final RulesBookTools tools = new RulesBookTools(search);

    @Test
    void returnsEachResultAsAnExcerptWithSectionAndPage() {
        when(search.search("cure wounds")).thenReturn(List.of(
                new Document("Cure Wounds\nLevel 1 Abjuration", Map.of("section", "Spells > Cure Wounds", "page_number", 121))));

        String result = tools.searchRulesBook("cure wounds");

        assertThat(result)
                .contains("<excerpt section=\"Spells > Cure Wounds\" page=\"121\">")
                .contains("Level 1 Abjuration")
                .endsWith("</excerpt>");
    }

    @Test
    void returnsNoResultsMarkerWhenNothingIsFound() {
        when(search.search("unknown")).thenReturn(List.of());

        assertThat(tools.searchRulesBook("unknown")).isEqualTo(RulesBookTools.NO_RESULTS);
    }
}
