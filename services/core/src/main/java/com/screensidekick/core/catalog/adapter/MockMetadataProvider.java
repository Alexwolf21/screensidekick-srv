package com.screensidekick.core.catalog.adapter;

import com.screensidekick.core.catalog.dto.EpisodeDto;
import com.screensidekick.core.catalog.dto.MediaDetailDto;
import com.screensidekick.core.catalog.dto.MediaSummaryDto;
import com.screensidekick.core.catalog.dto.TVSeasonDto;
import com.screensidekick.core.catalog.model.MediaType;
import com.screensidekick.core.catalog.port.MetadataProvider;
import com.screensidekick.core.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Component
public class MockMetadataProvider implements MetadataProvider {

    private static final List<MediaDetailDto> CATALOG = List.of(
            new MediaDetailDto(
                    1396, MediaType.TV, "Breaking Bad",
                    "A chemistry teacher diagnosed with inoperable lung cancer turns to manufacturing and selling methamphetamine with a former student.",
                    LocalDate.of(2008, 1, 20), List.of("Drama", "Crime", "Thriller"),
                    "/ggFHVNu6YYI5L9pCfOacjizRGt.jpg", new BigDecimal("8.90"), 5
            ),
            new MediaDetailDto(
                    60059, MediaType.TV, "Better Call Saul",
                    "Six years before Saul Goodman meets Walter White, small-time attorney Jimmy McGill hustles to build a reputation in Albuquerque.",
                    LocalDate.of(2015, 2, 8), List.of("Crime", "Drama"),
                    "/fC2HDm5t0kHl7mTm7jxMR31b7by.jpg", new BigDecimal("8.70"), 6
            ),
            new MediaDetailDto(
                    70523, MediaType.TV, "Dark",
                    "A missing child sets four families on a frantic hunt for answers as they unearth a mind-bending mystery spanning three generations.",
                    LocalDate.of(2017, 12, 1), List.of("Sci-Fi", "Mystery", "Drama"),
                    "/apbrbWs8M9lyOpJYU5WXrpFbk1Z.jpg", new BigDecimal("8.40"), 3
            ),
            new MediaDetailDto(
                    95396, MediaType.TV, "Severance",
                    "Mark leads a team of office workers whose memories have been surgically divided between their work and personal lives.",
                    LocalDate.of(2022, 2, 18), List.of("Drama", "Mystery", "Sci-Fi"),
                    "/lFf6LLrQjYldcZItzOkGmMMigP7.jpg", new BigDecimal("8.40"), 2
            ),
            new MediaDetailDto(
                    27205, MediaType.MOVIE, "Inception",
                    "A thief who steals corporate secrets through dream-sharing technology is given the inverse task of planting an idea.",
                    LocalDate.of(2010, 7, 16), List.of("Action", "Sci-Fi", "Adventure"),
                    "/9gk7adHYeDvHkCSEqAvQNLV5Uge.jpg", new BigDecimal("8.40"), null
            ),
            new MediaDetailDto(
                    157336, MediaType.MOVIE, "Interstellar",
                    "A team of explorers travel through a wormhole in space in an attempt to ensure humanity's survival.",
                    LocalDate.of(2014, 11, 7), List.of("Adventure", "Drama", "Sci-Fi"),
                    "/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg", new BigDecimal("8.40"), null
            ),
            new MediaDetailDto(
                    155, MediaType.MOVIE, "The Dark Knight",
                    "Batman raises the stakes in his war on crime and faces a rising criminal mastermind known as the Joker.",
                    LocalDate.of(2008, 7, 18), List.of("Drama", "Action", "Crime"),
                    "/qJ2tW6WMUDux911r6m7haRef0WH.jpg", new BigDecimal("8.50"), null
            )
    );

    private static final Map<String, List<EpisodeDto>> EPISODES_BY_SHOW_SEASON = Map.of(
            "1396:1", List.of(
                    new EpisodeDto(1, "Pilot", "Walter White learns he has terminal lung cancer and partners with Jesse Pinkman.", LocalDate.of(2008, 1, 20)),
                    new EpisodeDto(2, "Cat's in the Bag...", "Walt and Jesse attempt to dispose of two bodies in the desert.", LocalDate.of(2008, 1, 27)),
                    new EpisodeDto(3, "...And the Bag's in the River", "Walt faces a grim choice regarding Krazy-8 in Jesse's basement.", LocalDate.of(2008, 2, 10))
            ),
            "60059:1", List.of(
                    new EpisodeDto(1, "Uno", "Jimmy McGill struggles as a public defender and tries to land a big client.", LocalDate.of(2015, 2, 8)),
                    new EpisodeDto(2, "Mijo", "Jimmy's encounter with Tuco Salamanca forces him to negotiate for his life.", LocalDate.of(2015, 2, 9))
            ),
            "60059:2", List.of(
                    new EpisodeDto(1, "Switch", "Jimmy and Kim pull a con at a hotel bar while Mike deals with Pryce.", LocalDate.of(2016, 2, 15)),
                    new EpisodeDto(2, "Cobbler", "Mike helps Pryce retrieve his stolen baseball cards.", LocalDate.of(2016, 2, 22)),
                    new EpisodeDto(3, "Amarillo", "Jimmy bends ethics to recruit Sandpiper plaintiffs in Texas.", LocalDate.of(2016, 2, 29))
            ),
            "70523:1", List.of(
                    new EpisodeDto(1, "Secrets", "The disappearance of a teenager exposes hidden relationships in Winden.", LocalDate.of(2017, 12, 1)),
                    new EpisodeDto(2, "Lies", "Ulrich searches the Winden caves and finds a locked steel door.", LocalDate.of(2017, 12, 1))
            )
    );

    @Override
    public List<MediaSummaryDto> search(String query, MediaType mediaType) {
        String normalized = query.toLowerCase();
        return CATALOG.stream()
                .filter(item -> mediaType == null || item.mediaType() == mediaType)
                .filter(item -> item.title().toLowerCase().contains(normalized)
                        || item.overview().toLowerCase().contains(normalized)
                        || item.genres().stream().anyMatch(g -> g.toLowerCase().contains(normalized)))
                .map(item -> new MediaSummaryDto(
                        item.externalId(),
                        item.mediaType(),
                        item.title(),
                        item.overview(),
                        item.releaseDate(),
                        item.posterPath(),
                        item.rating()
                ))
                .toList();
    }

    @Override
    public MediaDetailDto getDetails(int externalId, MediaType mediaType) {
        return CATALOG.stream()
                .filter(item -> item.externalId() == externalId && item.mediaType() == mediaType)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(mediaType + " with id " + externalId + " not found"));
    }

    @Override
    public TVSeasonDto getSeason(int externalId, int seasonNumber) {
        MediaDetailDto show = getDetails(externalId, MediaType.TV);
        if (show.totalSeasons() == null || seasonNumber < 1 || seasonNumber > show.totalSeasons()) {
            throw new ResourceNotFoundException("TV show " + externalId + " season " + seasonNumber + " not found");
        }

        List<EpisodeDto> episodes = EPISODES_BY_SHOW_SEASON.getOrDefault(
                externalId + ":" + seasonNumber,
                List.of(
                        new EpisodeDto(1, "Episode 1", "Season " + seasonNumber + " premiere of " + show.title() + ".", show.releaseDate()),
                        new EpisodeDto(2, "Episode 2", "Second episode of " + show.title() + " Season " + seasonNumber + ".", show.releaseDate())
                )
        );

        return new TVSeasonDto(externalId, seasonNumber, episodes.size(), episodes);
    }
}
