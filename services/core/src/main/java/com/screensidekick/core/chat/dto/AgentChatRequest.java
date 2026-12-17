package com.screensidekick.core.chat.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.screensidekick.core.watchlist.dto.SpoilerBoundaryDto;

import java.util.List;
import java.util.UUID;

public record AgentChatRequest(
        @JsonProperty("user_id") UUID userId,
        @JsonProperty("conversation_id") UUID conversationId,
        String query,
        @JsonProperty("spoiler_boundaries") List<SpoilerBoundaryPayload> spoilerBoundaries
) {
    public record SpoilerBoundaryPayload(
            @JsonProperty("media_item_id") UUID mediaItemId,
            @JsonProperty("external_id") Integer externalId,
            @JsonProperty("media_type") String mediaType,
            String title,
            String status,
            @JsonProperty("max_season") int maxSeason,
            @JsonProperty("max_episode") int maxEpisode,
            boolean completed
    ) {
        public static SpoilerBoundaryPayload from(SpoilerBoundaryDto dto) {
            return new SpoilerBoundaryPayload(
                    dto.mediaItemId(),
                    dto.externalId(),
                    dto.mediaType().name(),
                    dto.title(),
                    dto.status().name(),
                    dto.maxSeason(),
                    dto.maxEpisode(),
                    dto.completed()
            );
        }
    }
}
