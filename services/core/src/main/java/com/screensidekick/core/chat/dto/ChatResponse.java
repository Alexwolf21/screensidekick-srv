package com.screensidekick.core.chat.dto;

import java.util.List;
import java.util.UUID;

public record ChatResponse(
        UUID conversationId,
        String answer,
        String intent,
        List<ReferencedTitleDto> referencedTitles,
        boolean spoilerFiltered,
        List<String> warnings
) {}
