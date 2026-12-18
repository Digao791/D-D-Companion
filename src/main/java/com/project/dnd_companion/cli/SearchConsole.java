package com.project.dnd_companion.cli;

import java.util.List;
import java.util.Scanner;

import org.springframework.ai.document.Document;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.project.dnd_companion.ingestion.SrdIngestionService;
import com.project.dnd_companion.search.SrdSearchService;

import lombok.RequiredArgsConstructor;

@Component
@Profile("search")
@RequiredArgsConstructor
public class SearchConsole implements CommandLineRunner {
    
    private final SrdIngestionService ingestion;
    private final SrdSearchService search;
    
    public void run(String... args) throws Exception {
        int indexed = ingestion.ingestIfMissing();
        if(indexed > 0) System.out.println("Indexed " + indexed + " chunks");

        Scanner scanner = new Scanner(System.in);
        while (true){
            System.out.print("\nAsk (enter to leave): ");
            if (!scanner.hasNextLine()) return;
            String question = scanner.nextLine().strip();
            if(question.isEmpty()) return;

            print(search.search(question));
        }
    }

    private void print(List<Document> results){
        for(Document doc : results){
            System.out.printf("  %.3f p.%s %s%n",
                    doc.getScore(),
                    doc.getMetadata().get("page_number"),
                    doc.getMetadata().get("section")
            );
        }
    }
    
}
