package com.agentic.trading.ai.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.time.Duration;

/**
 * Builds an {@link ChatLanguageModel} that talks the OpenAI chat-completions
 * protocol. Works against any OpenAI-compatible server (LM Studio, vLLM, llama.cpp
 * server, real OpenAI). LM Studio runs on :1234/v1 by default and accepts any
 * non-empty API key.
 *
 * The bean is @Lazy so no connection is opened until an AI service is invoked;
 * with trading.ai.enabled=false the model is never dereferenced.
 */
@Configuration
@EnableConfigurationProperties(AiProperties.class)
@Slf4j
public class OpenAiCompatibleConfig {

    @Bean
    @Lazy
    public ChatLanguageModel chatLanguageModel(AiProperties props) {
        log.info("[AI] constructing OpenAiChatModel baseUrl={} model={} (lazy)",
            props.getBaseUrl(), props.getModelName());
        return OpenAiChatModel.builder()
            .baseUrl(props.getBaseUrl())
            .apiKey(props.getApiKey())
            .modelName(props.getModelName())
            .temperature(props.getTemperature())
            .timeout(Duration.ofSeconds(props.getTimeoutSeconds()))
            .build();
    }
}
