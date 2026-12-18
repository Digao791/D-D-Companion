package com.project.dnd_companion.ingestion;

import java.io.File;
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

    public int ingest(){
        List<Document> chunks = chunker.split(reader.read());
        vectorStore.add(chunks);
        vectorStore.save(new File(properties.indexPath()));
        return chunks.size();
    }
}
