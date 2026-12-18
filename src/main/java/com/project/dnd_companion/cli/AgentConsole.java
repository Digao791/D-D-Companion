package com.project.dnd_companion.cli;

import java.util.Scanner;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.project.dnd_companion.agent.CompanionAgent;
import com.project.dnd_companion.ingestion.SrdIngestionService;

import lombok.RequiredArgsConstructor;

/** Terminal chat with the companion agent. Replaced by the desktop companion later. */
@Component
@Profile("!search")
@RequiredArgsConstructor
public class AgentConsole implements CommandLineRunner {

    private final SrdIngestionService ingestion;
    private final CompanionAgent agent;

    @Override
    public void run(String... args) {
        int indexed = ingestion.ingestIfMissing();
        if (indexed > 0) {
            System.out.println("Indexed " + indexed + " chunks");
        }

        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\nAsk the companion (enter to leave): ");
            if (!scanner.hasNextLine()) {
                return;
            }
            String question = scanner.nextLine().strip();
            if (question.isEmpty()) {
                return;
            }
            System.out.println("\n" + agent.ask(question));
        }
    }
}