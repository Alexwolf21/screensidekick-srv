package com.screensidekick.core.catalog.api;

import com.screensidekick.core.catalog.dto.MediaDetailDto;
import com.screensidekick.core.catalog.dto.MediaSummaryDto;
import com.screensidekick.core.catalog.dto.TVSeasonDto;
import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.catalog.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
@Validated
@Tag(name = "Catalogue", description = "Movie and TV show discovery with Redis caching")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/search")
    @Operation(summary = "Search titles", description = "Search movies and/or TV shows by title query.")
    public List<MediaSummaryDto> search(
            @Parameter(description = "Search query string", example = "Breaking Bad")
            @RequestParam @NotBlank(message = "query must not be blank") String query,
            @Parameter(description = "Optional media type filter (MOVIE or TV)")
            @RequestParam(required = false) MediaType type
    ) {
        return catalogService.searchTitles(query, type);
    }

    @GetMapping("/{mediaType}/{externalId}")
    @Operation(summary = "Get title details", description = "Fetch detailed metadata for a movie or TV show by its catalogue ID.")
    public MediaDetailDto getDetails(
            @PathVariable MediaType mediaType,
            @PathVariable @Min(1) int externalId
    ) {
        return catalogService.getTitleDetails(externalId, mediaType);
    }

    @GetMapping("/tv/{externalId}/seasons/{seasonNumber}")
    @Operation(summary = "Get TV season episodes", description = "Fetch episode list for a specific TV show season.")
    public TVSeasonDto getSeason(
            @PathVariable @Min(1) int externalId,
            @PathVariable @Min(0) int seasonNumber
    ) {
        return catalogService.getSeasonDetails(externalId, seasonNumber);
    }
}
