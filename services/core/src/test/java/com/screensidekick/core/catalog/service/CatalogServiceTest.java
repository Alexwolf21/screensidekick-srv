package com.screensidekick.core.catalog.service;

import com.screensidekick.core.catalog.dto.MediaDetailDto;
import com.screensidekick.core.catalog.dto.MediaSummaryDto;
import com.screensidekick.core.catalog.model.MediaItem;
import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.catalog.port.MetadataProvider;
import com.screensidekick.core.catalog.repository.MediaItemRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private MetadataProvider metadataProvider;

    @Mock
    private MediaItemRepository mediaItemRepository;

    @InjectMocks
    private CatalogService catalogService;

    @Test
    void searchTitlesTrimsQueryAndDelegatesToProvider() {
        var summary = new MediaSummaryDto(1396, MediaType.TV, "Breaking Bad", "A chemistry teacher...", LocalDate.of(2008, 1, 20), "/bb.jpg", new BigDecimal("8.90"));
        when(metadataProvider.search("Breaking Bad", MediaType.TV)).thenReturn(List.of(summary));

        List<MediaSummaryDto> result = catalogService.searchTitles("  Breaking Bad  ", MediaType.TV);

        assertThat(result).containsExactly(summary);
        verify(metadataProvider).search("Breaking Bad", MediaType.TV);
    }

    @Test
    void getOrSyncMediaItemReturnsExistingWithoutCallingProvider() {
        var existing = new MediaItem(UUID.randomUUID(), 1396, MediaType.TV, "Breaking Bad");
        when(mediaItemRepository.findByExternalIdAndMediaType(1396, MediaType.TV)).thenReturn(Optional.of(existing));

        MediaItem result = catalogService.getOrSyncMediaItem(1396, MediaType.TV);

        assertThat(result).isSameAs(existing);
        verify(metadataProvider, never()).getDetails(1396, MediaType.TV);
    }

    @Test
    void getOrSyncMediaItemFetchesAndSavesWhenMissing() {
        var details = new MediaDetailDto(
                1396, MediaType.TV, "Breaking Bad", "Overview",
                LocalDate.of(2008, 1, 20), List.of("Drama", "Crime"),
                "/bb.jpg", new BigDecimal("8.90"), 5
        );
        when(mediaItemRepository.findByExternalIdAndMediaType(1396, MediaType.TV)).thenReturn(Optional.empty());
        when(metadataProvider.getDetails(1396, MediaType.TV)).thenReturn(details);
        when(mediaItemRepository.save(any(MediaItem.class))).thenAnswer(inv -> inv.getArgument(0));

        MediaItem result = catalogService.getOrSyncMediaItem(1396, MediaType.TV);

        assertThat(result.getExternalId()).isEqualTo(1396);
        assertThat(result.getTitle()).isEqualTo("Breaking Bad");
        assertThat(result.getTotalSeasons()).isEqualTo(5);
        assertThat(result.getGenres()).containsExactly("Drama", "Crime");
        verify(mediaItemRepository).save(any(MediaItem.class));
    }
}
