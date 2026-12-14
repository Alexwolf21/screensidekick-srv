package com.screensidekick.core.catalog.dto;

import java.time.LocalDate;

public record EpisodeDto(
        Integer episodeNumber,
        String title,
        String overview,
        LocalDate airDate
) {}
