package com.screensidekick.core.catalog.port;

import com.screensidekick.core.catalog.dto.MediaDetailDto;
import com.screensidekick.core.catalog.dto.MediaSummaryDto;
import com.screensidekick.core.catalog.dto.TVSeasonDto;
import com.screensidekick.core.catalog.model.MediaType;

import java.util.List;

public interface MetadataProvider {

    List<MediaSummaryDto> search(String query, MediaType mediaType);

    MediaDetailDto getDetails(int externalId, MediaType mediaType);

    TVSeasonDto getSeason(int externalId, int seasonNumber);
}
