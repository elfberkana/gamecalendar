CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE events (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title        VARCHAR(200) NOT NULL,
    description  TEXT,
    start_time   TIMESTAMPTZ  NOT NULL,
    end_time     TIMESTAMPTZ  NOT NULL,
    timezone     VARCHAR(64)  NOT NULL,
    organizer_id UUID         NOT NULL REFERENCES users(id),
    event_type   VARCHAR(32)  NOT NULL,
    is_active    BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_events_time CHECK (end_time > start_time)
);

CREATE INDEX idx_events_range ON events USING GIST (tstzrange(start_time, end_time));
CREATE INDEX idx_events_organizer ON events (organizer_id, start_time);
CREATE INDEX idx_events_start ON events (start_time);