package com.screensidekick.core.watchlist.service;

import com.screensidekick.core.catalog.model.MediaItem;
import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.catalog.service.CatalogService;
import com.screensidekick.core.common.exception.ResourceNotFoundException;
import com.screensidekick.core.user.model.User;
import com.screensidekick.core.user.repository.UserRepository;
import com.screensidekick.core.watchlist.dto.AddWatchlistRequest;
import com.screensidekick.core.watchlist.dto.SpoilerBoundaryDto;
import com.screensidekick.core.watchlist.dto.UpdateProgressRequest;
import com.screensidekick.core.watchlist.dto.WatchlistEntryResponse;
import com.screensidekick.core.watchlist.model.WatchStatus;
import com.screensidekick.core.watchlist.model.WatchlistEntry;
import com.screensidekick.core.watchlist.repository.WatchlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final UserRepository userRepository;
    private final CatalogService catalogService;

    public WatchlistService(
            WatchlistRepository watchlistRepository,
            UserRepository userRepository,
            CatalogService catalogService
    ) {
        this.watchlistRepository = watchlistRepository;
        this.userRepository = userRepository;
        this.catalogService = catalogService;
    }

    @Transactional(readOnly = true)
    public List<WatchlistEntryResponse> getWatchlist(UUID userId, WatchStatus status) {
        List<WatchlistEntry> entries = status == null
                ? watchlistRepository.findByUserIdOrderByUpdatedAtDesc(userId)
                : watchlistRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(userId, status);

        return entries.stream().map(this::toResponse).toList();
    }

    @Transactional
    public WatchlistEntryResponse addOrUpdate(UUID userId, AddWatchlistRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        MediaItem mediaItem = catalogService.getOrSyncMediaItem(request.externalId(), request.mediaType());

        WatchlistEntry entry = watchlistRepository.findByUserIdAndMediaItemId(userId, mediaItem.getId())
                .orElseGet(() -> new WatchlistEntry(UUID.randomUUID(), user, mediaItem, request.status()));

        entry.setStatus(request.status());
        int season = request.currentSeason() != null ? request.currentSeason() : 0;
        int episode = request.currentEpisode() != null ? request.currentEpisode() : 0;
        validateProgressBounds(mediaItem, season, episode);

        entry.setCurrentSeason(season);
        entry.setCurrentEpisode(episode);
        entry.setUserRating(request.userRating());
        entry.setNotes(request.notes());
        entry.setUpdatedAt(Instant.now());

        return toResponse(watchlistRepository.save(entry));
    }

    @Transactional
    public WatchlistEntryResponse updateProgress(UUID userId, UUID entryId, UpdateProgressRequest request) {
        WatchlistEntry entry = watchlistRepository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Watchlist entry not found"));

        int season = request.currentSeason() != null ? request.currentSeason() : entry.getCurrentSeason();
        int episode = request.currentEpisode() != null ? request.currentEpisode() : entry.getCurrentEpisode();
        validateProgressBounds(entry.getMediaItem(), season, episode);

        entry.setCurrentSeason(season);
        entry.setCurrentEpisode(episode);

        if (request.status() != null) {
            entry.setStatus(request.status());
        } else if (season > 0 || episode > 0) {
            if (entry.getStatus() == WatchStatus.PLANNED) {
                entry.setStatus(WatchStatus.WATCHING);
            }
        }

        if (request.userRating() != null) {
            entry.setUserRating(request.userRating());
        }
        if (request.notes() != null) {
            entry.setNotes(request.notes());
        }
        entry.setUpdatedAt(Instant.now());

        return toResponse(watchlistRepository.save(entry));
    }

    @Transactional
    public void removeEntry(UUID userId, UUID entryId) {
        WatchlistEntry entry = watchlistRepository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Watchlist entry not found"));
        watchlistRepository.delete(entry);
    }

    @Transactional(readOnly = true)
    public List<SpoilerBoundaryDto> getSpoilerBoundaries(UUID userId) {
        return watchlistRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
                .map(entry -> new SpoilerBoundaryDto(
                        entry.getMediaItem().getId(),
                        entry.getMediaItem().getExternalId(),
                        entry.getMediaItem().getMediaType(),
                        entry.getMediaItem().getTitle(),
                        entry.getStatus(),
                        entry.getCurrentSeason(),
                        entry.getCurrentEpisode(),
                        entry.getStatus() == WatchStatus.COMPLETED
                ))
                .toList();
    }

    private void validateProgressBounds(MediaItem mediaItem, int season, int episode) {
        if (mediaItem.getMediaType() == MediaType.MOVIE && (season > 0 || episode > 0)) {
            throw new IllegalArgumentException("Season and episode progress only apply to TV shows");
        }
        if (mediaItem.getTotalSeasons() != null && season > mediaItem.getTotalSeasons()) {
            throw new IllegalArgumentException(
                    "Season " + season + " exceeds total seasons (" + mediaItem.getTotalSeasons() + ") for " + mediaItem.getTitle()
            );
        }
    }

    private WatchlistEntryResponse toResponse(WatchlistEntry entry) {
        MediaItem item = entry.getMediaItem();
        return new WatchlistEntryResponse(
                entry.getId(),
                item.getExternalId(),
                item.getMediaType(),
                item.getTitle(),
                item.getPosterPath(),
                entry.getStatus(),
                entry.getCurrentSeason(),
                entry.getCurrentEpisode(),
                item.getTotalSeasons(),
                entry.getUserRating(),
                entry.getNotes(),
                entry.getUpdatedAt()
        );
    }
}
