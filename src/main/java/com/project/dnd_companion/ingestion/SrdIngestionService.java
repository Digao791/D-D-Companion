package com.project.dnd_companion.ingestion;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.stereotype.Service;

import com.project.dnd_companion.config.IngestionProperties;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SrdIngestionService {
    
    private final SrdDocumentReader reader;
    private final SrdChunker chunker;
    private final SimpleVectorStore vectorStore;
    private final IngestionProperties properties;
    private final SpellSplitter spellSplitter;

    public int ingestIfMissing(){
        if(new File(properties.indexPath()).exists()) return 0;
        return ingest();
    }

    public int ingest(){
        List<Document> pages = reader.read();

        var documents = new ArrayList<Document>();
        documents.addAll(pages.stream().filter(page -> !spellSplitter.isSpellPage(page)).toList());
        documents.addAll(spellSplitter.split(pages.stream().filter(spellSplitter::isSpellPage).toList()));

        List<Document> chunks = chunker.split(documents);

        if (chunks.isEmpty()) {
            throw new IllegalStateException("The SRD produced no chunks; check app.ingestion.srd-path");
        }

        vectorStore.add(chunks);
        vectorStore.save(new File(properties.indexPath()));
        return chunks.size();
    }
}
