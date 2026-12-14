package com.screensidekick.core.watchlist.dto;

import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.watchlist.model.WatchStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WatchlistEntryResponse(
        UUID id,
        Integer externalId,
        MediaType mediaType,
        String title,
        String posterPath,
        WatchStatus status,
        Integer currentSeason,
        Integer currentEpisode,
        Integer totalSeasons,
        BigDecimal userRating,
        String notes,
        Instant updatedAt
) {}
