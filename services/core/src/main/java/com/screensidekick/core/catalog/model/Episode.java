package com.screensidekick.core.catalog.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "episodes",
        uniqueConstraints = @UniqueConstraint(name = "uq_episodes_season_number", columnNames = {"season_id", "episode_number"})
)
public class Episode {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "season_id", nullable = false)
    private TVSeason season;

    @Column(name = "episode_number", nullable = false)
    private Integer episodeNumber;

    @Column(length = 500)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String overview;

    @Column(name = "air_date")
    private LocalDate airDate;

    protected Episode() {
    }

    public Episode(UUID id, TVSeason season, Integer episodeNumber, String title, String overview, LocalDate airDate) {
        this.id = id;
        this.season = season;
        this.episodeNumber = episodeNumber;
        this.title = title;
        this.overview = overview;
        this.airDate = airDate;
    }

    public UUID getId() { return id; }
    public TVSeason getSeason() { return season; }
    public Integer getEpisodeNumber() { return episodeNumber; }
    public String getTitle() { return title; }
    public String getOverview() { return overview; }
    public LocalDate getAirDate() { return airDate; }
}
