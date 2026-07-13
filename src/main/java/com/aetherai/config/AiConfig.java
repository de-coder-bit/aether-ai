package com.aetherai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ChatClient is Spring AI's fluent facade over the auto-configured OpenAI ChatModel.
 * The EmbeddingModel and Pinecone VectorStore beans are auto-configured from application.yml.
 */
@Configuration
public class AiConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }
}
