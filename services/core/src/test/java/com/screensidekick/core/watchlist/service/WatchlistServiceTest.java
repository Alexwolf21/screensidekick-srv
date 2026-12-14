package com.screensidekick.core.watchlist.service;

import com.screensidekick.core.catalog.model.MediaItem;
import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.catalog.service.CatalogService;
import com.screensidekick.core.user.model.User;
import com.screensidekick.core.user.repository.UserRepository;
import com.screensidekick.core.watchlist.dto.AddWatchlistRequest;
import com.screensidekick.core.watchlist.dto.UpdateProgressRequest;
import com.screensidekick.core.watchlist.model.WatchStatus;
import com.screensidekick.core.watchlist.model.WatchlistEntry;
import com.screensidekick.core.watchlist.repository.WatchlistRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WatchlistServiceTest {

    @Mock
    private WatchlistRepository watchlistRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CatalogService catalogService;

    @InjectMocks
    private WatchlistService watchlistService;

    @Test
    void addOrUpdateSyncsMediaItemAndSavesEntry() {
        UUID userId = UUID.randomUUID();
        var user = new User(userId, "alice@example.com", "alice", "hash");
        var show = new MediaItem(UUID.randomUUID(), 60059, MediaType.TV, "Better Call Saul");
        show.setTotalSeasons(6);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(catalogService.getOrSyncMediaItem(60059, MediaType.TV)).thenReturn(show);
        when(watchlistRepository.findByUserIdAndMediaItemId(userId, show.getId())).thenReturn(Optional.empty());
        when(watchlistRepository.save(any(WatchlistEntry.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = watchlistService.addOrUpdate(
                userId,
                new AddWatchlistRequest(60059, MediaType.TV, WatchStatus.WATCHING, 2, 3, null, "Great show")
        );

        assertThat(response.title()).isEqualTo("Better Call Saul");
        assertThat(response.currentSeason()).isEqualTo(2);
        assertThat(response.currentEpisode()).isEqualTo(3);
        assertThat(response.status()).isEqualTo(WatchStatus.WATCHING);
    }

    @Test
    void updateProgressRejectsSeasonAboveTotalSeasons() {
        UUID userId = UUID.randomUUID();
        UUID entryId = UUID.randomUUID();
        var user = new User(userId, "alice@example.com", "alice", "hash");
        var show = new MediaItem(UUID.randomUUID(), 1396, MediaType.TV, "Breaking Bad");
        show.setTotalSeasons(5);
        var entry = new WatchlistEntry(entryId, user, show, WatchStatus.WATCHING);

        when(watchlistRepository.findByIdAndUserId(entryId, userId)).thenReturn(Optional.of(entry));

        assertThatThrownBy(() -> watchlistService.updateProgress(
                userId, entryId, new UpdateProgressRequest(null, 6, 1, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceeds total seasons");
    }

    @Test
    void getSpoilerBoundariesMapsProgress() {
        UUID userId = UUID.randomUUID();
        var user = new User(userId, "alice@example.com", "alice", "hash");
        var show = new MediaItem(UUID.randomUUID(), 60059, MediaType.TV, "Better Call Saul");
        var entry = new WatchlistEntry(UUID.randomUUID(), user, show, WatchStatus.WATCHING);
        entry.setCurrentSeason(2);
        entry.setCurrentEpisode(3);

        when(watchlistRepository.findByUserIdOrderByUpdatedAtDesc(userId)).thenReturn(List.of(entry));

        var boundaries = watchlistService.getSpoilerBoundaries(userId);

        assertThat(boundaries).hasSize(1);
        assertThat(boundaries.get(0).maxSeason()).isEqualTo(2);
        assertThat(boundaries.get(0).maxEpisode()).isEqualTo(3);
        assertThat(boundaries.get(0).completed()).isFalse();
    }
}
