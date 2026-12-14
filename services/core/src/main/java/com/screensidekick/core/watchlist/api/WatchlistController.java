package com.screensidekick.core.watchlist.api;

import com.screensidekick.core.auth.security.AuthenticatedUser;
import com.screensidekick.core.watchlist.dto.AddWatchlistRequest;
import com.screensidekick.core.watchlist.dto.SpoilerBoundaryDto;
import com.screensidekick.core.watchlist.dto.UpdateProgressRequest;
import com.screensidekick.core.watchlist.dto.WatchlistEntryResponse;
import com.screensidekick.core.watchlist.model.WatchStatus;
import com.screensidekick.core.watchlist.service.WatchlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/watchlist")
@Tag(name = "Watchlist", description = "User watchlist and season/episode progress tracking")
@SecurityRequirement(name = "bearerAuth")
public class WatchlistController {

    private final WatchlistService watchlistService;

    public WatchlistController(WatchlistService watchlistService) {
        this.watchlistService = watchlistService;
    }

    @GetMapping
    @Operation(summary = "Get watchlist", description = "Returns the authenticated user's watchlist, optionally filtered by status.")
    public List<WatchlistEntryResponse> getWatchlist(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(required = false) WatchStatus status
    ) {
        return watchlistService.getWatchlist(currentUser.id(), status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add or update watchlist entry", description = "Adds a movie or TV show to the user's watchlist or updates an existing entry.")
    public WatchlistEntryResponse addOrUpdate(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AddWatchlistRequest request
    ) {
        return watchlistService.addOrUpdate(currentUser.id(), request);
    }

    @PatchMapping("/{entryId}/progress")
    @Operation(summary = "Update watch progress", description = "Updates status, current season/episode, rating, or notes for a watchlist entry.")
    public WatchlistEntryResponse updateProgress(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID entryId,
            @Valid @RequestBody UpdateProgressRequest request
    ) {
        return watchlistService.updateProgress(currentUser.id(), entryId, request);
    }

    @DeleteMapping("/{entryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove from watchlist", description = "Deletes an entry from the user's watchlist.")
    public void removeEntry(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID entryId
    ) {
        watchlistService.removeEntry(currentUser.id(), entryId);
    }

    @GetMapping("/spoiler-boundaries")
    @Operation(summary = "Get spoiler boundaries", description = "Returns computed spoiler boundaries derived from the user's watchlist progress.")
    public List<SpoilerBoundaryDto> getSpoilerBoundaries(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return watchlistService.getSpoilerBoundaries(currentUser.id());
    }
}
