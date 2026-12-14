package com.screensidekick.core.catalog.repository;

import com.screensidekick.core.catalog.model.MediaItem;
import com.screensidekick.core.catalog.model.MediaType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MediaItemRepository extends JpaRepository<MediaItem, UUID> {

    Optional<MediaItem> findByExternalIdAndMediaType(Integer externalId, MediaType mediaType);
}
