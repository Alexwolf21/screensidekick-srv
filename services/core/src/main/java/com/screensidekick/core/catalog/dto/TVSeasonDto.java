package com.screensidekick.core.catalog.dto;

import java.util.List;

public record TVSeasonDto(
        Integer externalId,
        Integer seasonNumber,
        Integer episodeCount,
        List<EpisodeDto> episodes
) {}
