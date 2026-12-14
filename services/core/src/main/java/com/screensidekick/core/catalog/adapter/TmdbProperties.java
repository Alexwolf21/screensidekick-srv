package com.screensidekick.core.catalog.adapter;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "screensidekick.tmdb")
public record TmdbProperties(
        String baseUrl,
        String apiKey
) {}
