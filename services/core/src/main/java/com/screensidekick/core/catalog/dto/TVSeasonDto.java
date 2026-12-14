package com.screensidekick.core.catalog.dto;

import java.util.List;

public record TVSeasonDto(
        Integer tmdbId,
        Integer seasonNumber,
        Integer episodeCount,
        List<EpisodeDto> episodes
) {}
