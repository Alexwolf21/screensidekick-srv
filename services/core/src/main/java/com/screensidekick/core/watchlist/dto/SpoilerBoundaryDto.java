package com.screensidekick.core.watchlist.dto;

import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.watchlist.model.WatchStatus;

import java.util.UUID;

public record SpoilerBoundaryDto(
        UUID mediaItemId,
        Integer externalId,
        MediaType mediaType,
        String title,
        WatchStatus status,
        int maxSeason,
        int maxEpisode,
        boolean completed
) {}
