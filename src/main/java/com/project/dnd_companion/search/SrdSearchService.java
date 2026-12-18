package com.project.dnd_companion.search;

import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SrdSearchService {
    
    private static final int TOP_K = 4;
    private final SimpleVectorStore vectorStore;

    public List<Document> search(String question){
        SearchRequest request = SearchRequest.builder()
            .query(question)
            .topK(TOP_K)
            .build();
        return vectorStore.similaritySearch(request);
    }
}
