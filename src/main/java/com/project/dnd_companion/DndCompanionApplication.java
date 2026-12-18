package com.project.dnd_companion;

import java.util.Comparator;
import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

import com.project.dnd_companion.ingestion.SrdChunker;
import com.project.dnd_companion.ingestion.SrdDocumentReader;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DndCompanionApplication {

	public static void main(String[] args) {
		SpringApplication.run(DndCompanionApplication.class, args);
	}

	@Bean
	CommandLineRunner readerSmokeTest(SrdDocumentReader reader, SrdChunker chunker)
	{
		return args -> {
			 List<Document> documents = chunker.split(reader.read());
			 documents.stream().mapToInt(
				d -> d.getText().length()
			 ).summaryStatistics();

			 System.out.println(documents.get(20));
			};

			
	}

	private void printDoc(List<Document> documents){

		System.out.println("Documents:" + documents.size());
			documents.stream().skip(4).limit(5).forEach(
				doc -> System.out.printf("p.%s %s | %s%n",
						doc.getMetadata().get("page_number"),
						doc.getMetadata().get("section"),
						preview(doc.getText())
				)
			);

			long empty = documents.stream().
				filter(doc -> doc.getText() == null || doc.getText().isBlank())
				.count();
			System.out.println("Empty documents: " + empty);
			documents.stream()	
				.max(Comparator.comparingInt
					( doc -> doc.getText() == null ? 0 : doc.getText().length()))
					.ifPresent(doc -> System.out.printf("Largest: %s (%d chars)%n",
						doc.getMetadata().get("section"), doc.getText().length()
					));
	}

	private static String preview(String text){
		if(text == null) return "";
		String singleLine = text.replaceAll("\\s+", " ").strip();
		return singleLine.length() > 80 ? singleLine.substring(0, 80)
			+ "..." : singleLine;
	}

}
