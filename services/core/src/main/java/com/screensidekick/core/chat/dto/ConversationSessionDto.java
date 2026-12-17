package com.screensidekick.core.chat.dto;

import java.time.Instant;
import java.util.UUID;

public record ConversationSessionDto(
        UUID id,
        String title,
        Instant createdAt,
        Instant lastMessageAt
) {}
