package com.professor.agent;

import com.professor.agent.service.storage.StorageProperties;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

import static org.mockito.Mockito.mock;

@Configuration
@Profile("test")
public class MockRagConfig {

    @Bean
    public StorageProperties storageProperties() {
        StorageProperties properties = new StorageProperties();
        properties.setLocation("uploads");
        return properties;
    }

    @Bean
    @Primary
    public VectorStore vectorStore() {
        return mock(VectorStore.class);
    }

    @Bean
    public EmbeddingModel embeddingModel() {
        return mock(EmbeddingModel.class);
    }

    @Bean
    @Primary
    public ChatClient teachingClient() {
        return mock(ChatClient.class);
    }

    @Bean(name = "structuredClient")
    public ChatClient structuredClient() {
        return mock(ChatClient.class);
    }
}
