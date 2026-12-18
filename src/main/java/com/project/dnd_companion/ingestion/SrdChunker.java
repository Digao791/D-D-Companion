package com.project.dnd_companion.ingestion;

import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Component;

@Component
public class SrdChunker {

    private final TokenTextSplitter splitter = 
        TokenTextSplitter.builder()
            .withChunkSize(300)
            .withChunkOverlap(50)
            .withMinChunkSizeChars(200)
            .withMinChunkLengthToEmbed(20)
            .build();

    public List<Document> split(List<Document> pages){
        return splitter.apply(pages);
    }
    
}
