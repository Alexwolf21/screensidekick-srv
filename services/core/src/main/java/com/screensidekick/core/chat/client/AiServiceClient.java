package com.screensidekick.core.chat.client;

import com.screensidekick.core.chat.dto.AgentChatRequest;
import com.screensidekick.core.chat.dto.AgentChatResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.util.List;

@Component
@EnableConfigurationProperties(AiServiceProperties.class)
public class AiServiceClient {

    private static final Logger log = LoggerFactory.getLogger(AiServiceClient.class);

    private final RestClient restClient;

    public AiServiceClient(RestClient.Builder restClientBuilder, AiServiceProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        this.restClient = restClientBuilder
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .baseUrl(properties.baseUrl())
                .build();
    }

    @CircuitBreaker(name = "aiService", fallbackMethod = "chatFallback")
    @Retry(name = "aiService")
    public AgentChatResponse chat(AgentChatRequest request, String requestId) {
        return restClient.post()
                .uri("/api/v1/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Request-ID", requestId)
                .body(request)
                .retrieve()
                .body(AgentChatResponse.class);
    }

    @SuppressWarnings("unused")
    private AgentChatResponse chatFallback(AgentChatRequest request, String requestId, Throwable throwable) {
        log.warn("AI service call failed for requestId={}: {}", requestId, throwable.getMessage());
        return new AgentChatResponse(
                request.conversationId(),
                "The AI companion is temporarily unavailable. Please try again shortly.",
                "FALLBACK",
                List.of(),
                false,
                List.of("AI service is currently unreachable; fallback response returned.")
        );
    }
}
