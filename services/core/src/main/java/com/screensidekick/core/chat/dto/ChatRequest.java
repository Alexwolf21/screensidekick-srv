package com.screensidekick.core.chat.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record ChatRequest(
        UUID conversationId,
        @NotBlank(message = "query must not be blank") String query
) {}
