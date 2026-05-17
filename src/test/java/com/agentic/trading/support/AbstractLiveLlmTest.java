package com.agentic.trading.support;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Assumptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Live test base for the OpenAI-compatible LLM server (LM Studio on :1234/v1). */
@Tag("live")
public abstract class AbstractLiveLlmTest extends AbstractIntegrationTest {

    @Value("${trading.ai.base-url}")
    private String baseUrl;

    @Value("${trading.ai.model-name}")
    private String modelName;

    @DynamicPropertySource
    static void enableAi(DynamicPropertyRegistry r) {
        r.add("trading.ai.enabled", () -> "true");
    }

    @BeforeEach
    void ensureModelLoaded() {
        Assumptions.assumeTrue(
            LlmProbe.modelPresent(baseUrl, modelName),
            "LLM model " + modelName + " not loaded at " + baseUrl + " — skipping live AI test");
    }
}
