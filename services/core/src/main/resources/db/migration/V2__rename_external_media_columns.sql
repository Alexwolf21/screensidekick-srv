-- Rename provider-specific TMDB columns to provider-agnostic names

ALTER TABLE media_items RENAME COLUMN tmdb_id TO external_id;
ALTER TABLE media_items RENAME COLUMN tmdb_rating TO rating;
ALTER TABLE media_items RENAME CONSTRAINT uq_media_items_tmdb_type TO uq_media_items_external_type;
