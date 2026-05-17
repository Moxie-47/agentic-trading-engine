package com.agentic.trading.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Checks whether an OpenAI-compatible server (LM Studio, vLLM, etc.) has the named model loaded. */
public final class LlmProbe {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(2))
        .build();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private LlmProbe() {}

    public static boolean modelPresent(String baseUrl, String modelName) {
        try {
            String url = baseUrl.endsWith("/") ? baseUrl + "models" : baseUrl + "/models";
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(3))
                .GET().build();
            HttpResponse<String> res = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) return false;
            JsonNode data = MAPPER.readTree(res.body()).path("data");
            for (JsonNode model : data) {
                if (modelName.equals(model.path("id").asText())) return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}
