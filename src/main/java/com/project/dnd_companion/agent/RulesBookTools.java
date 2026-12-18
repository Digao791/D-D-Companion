package com.project.dnd_companion.agent;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.project.dnd_companion.search.SrdSearchService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class RulesBookTools {
    
    
    static final String NO_RESULTS = "NO_RESULTS";

    private final SrdSearchService search;

    @Tool(description = """
            Searches the D&D 5e (2024) System Reference Document and returns the most relevant
            excerpts, each with its section and page. Use it for any question about rules,
            conditions, spells, classes, species, equipment or monsters.""")
    public String searchRulesBook(
        @ToolParam(description = "A short search query in English, e.g. 'grappled condition' or 'cure wounds'" )
            String query){

        log.info("searchRulesBook called with query: {}", query);
        List<Document> results = search.search(query);
        if (results.isEmpty()) {
            return NO_RESULTS;
        }
        return results.stream().map(this::toExcerpt).collect(Collectors.joining("\n\n"));
    }

    private String toExcerpt(Document doc) {
        return """
                <excerpt section="%s" page="%s">
                %s
                </excerpt>""".formatted(
                doc.getMetadata().get("section"),
                doc.getMetadata().get("page_number"),
                doc.getText());
    }
}
