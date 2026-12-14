package com.screensidekick.core.catalog.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "tv_seasons",
        uniqueConstraints = @UniqueConstraint(name = "uq_tv_seasons_media_season", columnNames = {"media_item_id", "season_number"})
)
public class TVSeason {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "media_item_id", nullable = false)
    private MediaItem mediaItem;

    @Column(name = "season_number", nullable = false)
    private Integer seasonNumber;

    @Column(name = "episode_count", nullable = false)
    private Integer episodeCount = 0;

    @OneToMany(mappedBy = "season", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Episode> episodes = new ArrayList<>();

    protected TVSeason() {
    }

    public TVSeason(UUID id, MediaItem mediaItem, Integer seasonNumber, Integer episodeCount) {
        this.id = id;
        this.mediaItem = mediaItem;
        this.seasonNumber = seasonNumber;
        this.episodeCount = episodeCount;
    }

    public UUID getId() { return id; }
    public MediaItem getMediaItem() { return mediaItem; }
    public Integer getSeasonNumber() { return seasonNumber; }
    public Integer getEpisodeCount() { return episodeCount; }
    public void setEpisodeCount(Integer episodeCount) { this.episodeCount = episodeCount; }
    public List<Episode> getEpisodes() { return episodes; }
}
