package com.screensidekick.core.chat.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "screensidekick.ai-service")
public record AiServiceProperties(
        String baseUrl
) {}
