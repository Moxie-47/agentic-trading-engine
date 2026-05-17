package com.agentic.trading.ai.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.time.Duration;

/**
 * Provides a {@link ChatLanguageModel} bean. The bean is lazily initialized
 * so we never open a connection to Ollama unless an AI service actively
 * requests it. With trading.ai.enabled=false (default) the model is never
 * dereferenced and Ollama need not be running.
 */
@Configuration
@EnableConfigurationProperties(AiProperties.class)
@Slf4j
public class OllamaConfig {

    @Bean
    @Lazy
    public ChatLanguageModel ollamaChatModel(AiProperties props) {
        log.info("[AI] constructing OllamaChatModel for {} model={} (lazy - no connection until used)",
            props.getOllamaUrl(), props.getModelName());
        return OllamaChatModel.builder()
            .baseUrl(props.getOllamaUrl())
            .modelName(props.getModelName())
            .temperature(props.getTemperature())
            .timeout(Duration.ofSeconds(props.getTimeoutSeconds()))
            .build();
    }
}
