package com.screensidekick.core.catalog.service;

import com.screensidekick.core.catalog.dto.MediaDetailDto;
import com.screensidekick.core.catalog.dto.MediaSummaryDto;
import com.screensidekick.core.catalog.dto.TVSeasonDto;
import com.screensidekick.core.catalog.model.MediaItem;
import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.catalog.port.MetadataProvider;
import com.screensidekick.core.catalog.repository.MediaItemRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CatalogService {

    private final MetadataProvider metadataProvider;
    private final MediaItemRepository mediaItemRepository;

    public CatalogService(MetadataProvider metadataProvider, MediaItemRepository mediaItemRepository) {
        this.metadataProvider = metadataProvider;
        this.mediaItemRepository = mediaItemRepository;
    }

    @Cacheable(
            cacheNames = "catalog:search",
            key = "(#mediaType != null ? #mediaType.name() : 'ALL') + ':' + #query.trim().toLowerCase()"
    )
    public List<MediaSummaryDto> searchTitles(String query, MediaType mediaType) {
        return metadataProvider.search(query.trim(), mediaType);
    }

    @Cacheable(
            cacheNames = "catalog:details",
            key = "#mediaType.name() + ':' + #tmdbId"
    )
    public MediaDetailDto getTitleDetails(int tmdbId, MediaType mediaType) {
        return metadataProvider.getDetails(tmdbId, mediaType);
    }

    @Cacheable(
            cacheNames = "catalog:season",
            key = "#tmdbId + ':S' + #seasonNumber"
    )
    public TVSeasonDto getSeasonDetails(int tmdbId, int seasonNumber) {
        return metadataProvider.getSeason(tmdbId, seasonNumber);
    }

    @Transactional
    public MediaItem getOrSyncMediaItem(int tmdbId, MediaType mediaType) {
        return mediaItemRepository.findByTmdbIdAndMediaType(tmdbId, mediaType)
                .orElseGet(() -> {
                    MediaDetailDto details = getTitleDetails(tmdbId, mediaType);
                    MediaItem item = new MediaItem(UUID.randomUUID(), details.tmdbId(), details.mediaType(), details.title());
                    item.setOverview(details.overview());
                    item.setReleaseDate(details.releaseDate());
                    item.setGenres(details.genres());
                    item.setPosterPath(details.posterPath());
                    item.setTmdbRating(details.rating());
                    item.setTotalSeasons(details.totalSeasons());
                    item.setLastSyncedAt(Instant.now());
                    return mediaItemRepository.save(item);
                });
    }
}
