package com.screensidekick.core.catalog.dto;

import com.screensidekick.core.catalog.model.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record MediaDetailDto(
        Integer externalId,
        MediaType mediaType,
        String title,
        String overview,
        LocalDate releaseDate,
        List<String> genres,
        String posterPath,
        BigDecimal rating,
        Integer totalSeasons
) {}
