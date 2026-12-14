package com.screensidekick.core.watchlist.dto;

import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.watchlist.model.WatchStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AddWatchlistRequest(
        @NotNull @Min(1) Integer externalId,
        @NotNull MediaType mediaType,
        @NotNull WatchStatus status,
        @Min(0) Integer currentSeason,
        @Min(0) Integer currentEpisode,
        @DecimalMin("0.0") @DecimalMax("10.0") BigDecimal userRating,
        String notes
) {}
