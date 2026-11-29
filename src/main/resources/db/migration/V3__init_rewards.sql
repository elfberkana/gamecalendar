CREATE TABLE daily_reward_configs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reward_key      VARCHAR(64)  NOT NULL UNIQUE,
    reward_type     VARCHAR(32)  NOT NULL,
    amount          INT          NOT NULL,
    schedule_type   VARCHAR(16)  NOT NULL,
    cron_expr       VARCHAR(64),
    reset_timezone  VARCHAR(64)  NOT NULL,
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE player_reward_claims (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    player_id         UUID         NOT NULL REFERENCES users(id),
    reward_config_id  UUID         NOT NULL REFERENCES daily_reward_configs(id),
    claim_date        DATE         NOT NULL,
    claimed_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_player_reward_date UNIQUE (player_id, reward_config_id, claim_date)
);

CREATE INDEX idx_claims_player ON player_reward_claims (player_id, claim_date);