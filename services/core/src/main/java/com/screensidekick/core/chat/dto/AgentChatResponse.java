package com.screensidekick.core.chat.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AgentChatResponse(
        @JsonProperty("conversation_id") UUID conversationId,
        String answer,
        String intent,
        @JsonProperty("referenced_titles") List<ReferencedTitleDto> referencedTitles,
        @JsonProperty("spoiler_filtered") boolean spoilerFiltered,
        List<String> warnings
) {}
