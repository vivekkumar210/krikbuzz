package com.Krikbuzz.demo.ai;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

@Component
public class LlmClient {
    private final RestClient http;
    private final String model;

    public LlmClient(@Value("${llm.base-url}") String url,
                     @Value("${llm.api-key}") String key,
                     @Value("${llm.model}") String model) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        this.http = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeader("Authorization", "Bearer " + key).build();
        this.model = model;
    }

    public String complete(String system, String user) {
        JsonNode reply = http.post().uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("model", model, "messages", List.of(
                        Map.of("role", "system", "content", system),
                        Map.of("role", "user", "content", user))))
                .retrieve().body(JsonNode.class);
        return reply.path("choices").path(0).path("message").path("content").asString("").strip();
    }
}