package com.screensidekick.core.catalog.adapter;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.screensidekick.core.catalog.dto.EpisodeDto;
import com.screensidekick.core.catalog.dto.MediaDetailDto;
import com.screensidekick.core.catalog.dto.MediaSummaryDto;
import com.screensidekick.core.catalog.dto.TVSeasonDto;
import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.catalog.port.MetadataProvider;
import com.screensidekick.core.common.exception.ExternalServiceException;
import com.screensidekick.core.common.exception.ResourceNotFoundException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

@Component
@EnableConfigurationProperties(TmdbProperties.class)
public class TMDBAdapter implements MetadataProvider {

    private final RestClient restClient;
    private final TmdbProperties properties;

    public TMDBAdapter(RestClient.Builder restClientBuilder, TmdbProperties properties) {
        this.properties = properties;
        this.restClient = restClientBuilder
                .baseUrl(properties.baseUrl())
                .build();
    }

    @Override
    @CircuitBreaker(name = "tmdb")
    @Retry(name = "tmdb")
    public List<MediaSummaryDto> search(String query, MediaType mediaType) {
        ensureApiKeyConfigured();
        String path = switch (mediaType) {
            case MOVIE -> "/search/movie";
            case TV -> "/search/tv";
            case null -> "/search/multi";
        };

        TmdbSearchResponse response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(path)
                        .queryParam("api_key", properties.apiKey())
                        .queryParam("query", query)
                        .queryParam("include_adult", false) //Default no 18+
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new ExternalServiceException("TMDB search failed with HTTP " + res.getStatusCode().value());
                })
                .body(TmdbSearchResponse.class);

        if (response == null || response.results() == null) {
            return List.of();
        }

        return response.results().stream()
                .filter(item -> mediaType != null || "movie".equals(item.mediaType()) || "tv".equals(item.mediaType()))
                .map(item -> toSummaryDto(item, mediaType))
                .toList();
    }

    @Override
    @CircuitBreaker(name = "tmdb")
    @Retry(name = "tmdb")
    public MediaDetailDto getDetails(int tmdbId, MediaType mediaType) {
        ensureApiKeyConfigured();
        String path = mediaType == MediaType.MOVIE ? "/movie/{id}" : "/tv/{id}";

        TmdbDetailResponse response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(path)
                        .queryParam("api_key", properties.apiKey())
                        .build(tmdbId))
                .retrieve()
                .onStatus(status -> status.value() == 404, (req, res) -> {
                    throw new ResourceNotFoundException(mediaType + " with TMDB id " + tmdbId + " not found");
                })
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new ExternalServiceException("TMDB details lookup failed with HTTP " + res.getStatusCode().value());
                })
                .body(TmdbDetailResponse.class);

        if (response == null) {
            throw new ResourceNotFoundException(mediaType + " with TMDB id " + tmdbId + " not found");
        }

        String title = mediaType == MediaType.MOVIE ? response.title() : response.name();
        LocalDate releaseDate = parseDate(mediaType == MediaType.MOVIE ? response.releaseDate() : response.firstAirDate());
        List<String> genres = response.genres() == null
                ? List.of()
                : response.genres().stream().map(TmdbGenre::name).toList();

        return new MediaDetailDto(
                response.id(),
                mediaType,
                title,
                response.overview(),
                releaseDate,
                genres,
                response.posterPath(),
                toRating(response.voteAverage()),
                mediaType == MediaType.TV ? response.numberOfSeasons() : null
        );
    }

    @Override
    @CircuitBreaker(name = "tmdb")
    @Retry(name = "tmdb")
    public TVSeasonDto getSeason(int tmdbId, int seasonNumber) {
        ensureApiKeyConfigured();

        TmdbSeasonResponse response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/tv/{id}/season/{seasonNumber}")
                        .queryParam("api_key", properties.apiKey())
                        .build(tmdbId, seasonNumber))
                .retrieve()
                .onStatus(status -> status.value() == 404, (req, res) -> {
                    throw new ResourceNotFoundException("TV show " + tmdbId + " season " + seasonNumber + " not found");
                })
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new ExternalServiceException("TMDB season lookup failed with HTTP " + res.getStatusCode().value());
                })
                .body(TmdbSeasonResponse.class);

        if (response == null) {
            throw new ResourceNotFoundException("TV show " + tmdbId + " season " + seasonNumber + " not found");
        }

        List<EpisodeDto> episodes = response.episodes() == null
                ? List.of()
                : response.episodes().stream()
                .map(ep -> new EpisodeDto(
                        ep.episodeNumber(),
                        ep.name(),
                        ep.overview(),
                        parseDate(ep.airDate())
                ))
                .toList();

        return new TVSeasonDto(
                tmdbId,
                response.seasonNumber(),
                episodes.size(),
                episodes
        );
    }

    private void ensureApiKeyConfigured() {
        if (!StringUtils.hasText(properties.apiKey())) {
            throw new ExternalServiceException("TMDB API key is not configured. Set TMDB_API_KEY in environment.");
        }
    }

    private MediaSummaryDto toSummaryDto(TmdbSearchResult item, MediaType requestedType) {
        MediaType resolvedType = requestedType != null
                ? requestedType
                : ("tv".equalsIgnoreCase(item.mediaType()) ? MediaType.TV : MediaType.MOVIE);

        String title = resolvedType == MediaType.MOVIE ? item.title() : item.name();
        LocalDate releaseDate = parseDate(resolvedType == MediaType.MOVIE ? item.releaseDate() : item.firstAirDate());

        return new MediaSummaryDto(
                item.id(),
                resolvedType,
                title,
                item.overview(),
                releaseDate,
                item.posterPath(),
                toRating(item.voteAverage())
        );
    }

    private static LocalDate parseDate(String rawDate) {
        if (!StringUtils.hasText(rawDate)) {
            return null;
        }
        try {
            return LocalDate.parse(rawDate);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private static BigDecimal toRating(Double voteAverage) {
        if (voteAverage == null) {
            return null;
        }
        return BigDecimal.valueOf(voteAverage).setScale(2, RoundingMode.HALF_UP);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TmdbSearchResponse(List<TmdbSearchResult> results) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TmdbSearchResult(
            Integer id,
            @JsonProperty("media_type") String mediaType,
            String title,
            String name,
            String overview,
            @JsonProperty("release_date") String releaseDate,
            @JsonProperty("first_air_date") String firstAirDate,
            @JsonProperty("poster_path") String posterPath,
            @JsonProperty("vote_average") Double voteAverage
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TmdbDetailResponse(
            Integer id,
            String title,
            String name,
            String overview,
            @JsonProperty("release_date") String releaseDate,
            @JsonProperty("first_air_date") String firstAirDate,
            List<TmdbGenre> genres,
            @JsonProperty("poster_path") String posterPath,
            @JsonProperty("vote_average") Double voteAverage,
            @JsonProperty("number_of_seasons") Integer numberOfSeasons
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TmdbGenre(Integer id, String name) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TmdbSeasonResponse(
            @JsonProperty("season_number") Integer seasonNumber,
            List<TmdbEpisode> episodes
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TmdbEpisode(
            @JsonProperty("episode_number") Integer episodeNumber,
            String name,
            String overview,
            @JsonProperty("air_date") String airDate
    ) {}
}
