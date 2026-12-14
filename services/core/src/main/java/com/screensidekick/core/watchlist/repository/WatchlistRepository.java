package com.screensidekick.core.watchlist.repository;

import com.screensidekick.core.watchlist.model.WatchStatus;
import com.screensidekick.core.watchlist.model.WatchlistEntry;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WatchlistRepository extends JpaRepository<WatchlistEntry, UUID> {

    @EntityGraph(attributePaths = "mediaItem")
    List<WatchlistEntry> findByUserIdOrderByUpdatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = "mediaItem")
    List<WatchlistEntry> findByUserIdAndStatusOrderByUpdatedAtDesc(UUID userId, WatchStatus status);

    @EntityGraph(attributePaths = "mediaItem")
    Optional<WatchlistEntry> findByUserIdAndMediaItemId(UUID userId, UUID mediaItemId);

    @EntityGraph(attributePaths = "mediaItem")
    Optional<WatchlistEntry> findByIdAndUserId(UUID id, UUID userId);
}
