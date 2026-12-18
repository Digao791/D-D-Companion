package com.project.dnd_companion.config;

import java.io.File;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class VectorStoreConfig {
    
    @Bean
    SimpleVectorStore vectorStore (EmbeddingModel embeddingModel, 
        IngestionProperties properties){

        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        File index = new File(properties.indexPath());
        if(index.exists()){
            store.load(index);
        }
        return store;
    }
}
