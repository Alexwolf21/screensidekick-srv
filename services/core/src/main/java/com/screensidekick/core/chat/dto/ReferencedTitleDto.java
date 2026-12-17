package com.screensidekick.core.chat.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.screensidekick.core.catalog.model.MediaType;

import java.math.BigDecimal;

public record ReferencedTitleDto(
        @JsonProperty("external_id") Integer externalId,
        @JsonProperty("media_type") MediaType mediaType,
        String title,
        BigDecimal rating
) {}
