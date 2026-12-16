-- Схема таблицы динамических маркетинговых правил и акций Kaspi
CREATE TABLE IF NOT EXISTS pricing_rules (
    id                   BIGSERIAL PRIMARY KEY,
    campaign_code        VARCHAR(64)    NOT NULL,
    condition_expression TEXT           NOT NULL,
    bonus_rate           NUMERIC(6, 4)  NOT NULL,
    priority             INT            NOT NULL DEFAULT 0,
    active               BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_pricing_rules_active_priority
    ON pricing_rules (active, priority DESC);
