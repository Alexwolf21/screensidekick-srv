-- ScreenSidekick Core Service: Initial PostgreSQL Schema (V1)

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    preferences JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE media_items (
    id UUID PRIMARY KEY,
    tmdb_id INTEGER NOT NULL,
    media_type VARCHAR(16) NOT NULL CHECK (media_type IN ('MOVIE', 'TV')),
    title VARCHAR(500) NOT NULL,
    overview TEXT,
    release_date DATE,
    genres JSONB NOT NULL DEFAULT '[]'::jsonb,
    poster_path VARCHAR(500),
    tmdb_rating NUMERIC(4, 2),
    total_seasons INTEGER,
    last_synced_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_media_items_tmdb_type UNIQUE (tmdb_id, media_type)
);

CREATE TABLE tv_seasons (
    id UUID PRIMARY KEY,
    media_item_id UUID NOT NULL REFERENCES media_items(id) ON DELETE CASCADE,
    season_number INTEGER NOT NULL CHECK (season_number >= 0),
    episode_count INTEGER NOT NULL DEFAULT 0 CHECK (episode_count >= 0),
    CONSTRAINT uq_tv_seasons_media_season UNIQUE (media_item_id, season_number)
);

CREATE TABLE episodes (
    id UUID PRIMARY KEY,
    season_id UUID NOT NULL REFERENCES tv_seasons(id) ON DELETE CASCADE,
    episode_number INTEGER NOT NULL CHECK (episode_number >= 1),
    title VARCHAR(500),
    overview TEXT,
    air_date DATE,
    CONSTRAINT uq_episodes_season_number UNIQUE (season_id, episode_number)
);

CREATE TABLE watchlist_entries (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    media_item_id UUID NOT NULL REFERENCES media_items(id) ON DELETE CASCADE,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PLANNED', 'WATCHING', 'COMPLETED', 'DROPPED')),
    current_season INTEGER NOT NULL DEFAULT 0 CHECK (current_season >= 0),
    current_episode INTEGER NOT NULL DEFAULT 0 CHECK (current_episode >= 0),
    user_rating NUMERIC(3, 1) CHECK (user_rating IS NULL OR (user_rating >= 0.0 AND user_rating <= 10.0)),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_watchlist_user_media UNIQUE (user_id, media_item_id)
);

CREATE TABLE conversation_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL DEFAULT 'New Conversation',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_message_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_tv_seasons_media_item_id ON tv_seasons (media_item_id);
CREATE INDEX idx_episodes_season_id ON episodes (season_id);
CREATE INDEX idx_watchlist_user_status ON watchlist_entries (user_id, status);
CREATE INDEX idx_conversation_sessions_user_last_msg ON conversation_sessions (user_id, last_message_at DESC);
