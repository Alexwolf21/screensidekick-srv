package com.screensidekick.core.catalog.dto;

import com.screensidekick.core.catalog.model.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MediaSummaryDto(
        Integer tmdbId,
        MediaType mediaType,
        String title,
        String overview,
        LocalDate releaseDate,
        String posterPath,
        BigDecimal rating
) {}
