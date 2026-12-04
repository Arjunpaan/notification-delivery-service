CREATE TABLE notifications (
    id          UUID PRIMARY KEY,
    channel     VARCHAR(10)   NOT NULL,
    recipient   VARCHAR(255)  NOT NULL,
    message     VARCHAR(2000) NOT NULL,
    status      VARCHAR(10)   NOT NULL,
    attempts    INT           NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE outbox (
    id              BIGSERIAL PRIMARY KEY,
    notification_id UUID        NOT NULL REFERENCES notifications (id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ
);

CREATE INDEX idx_outbox_unpublished ON outbox (id) WHERE published_at IS NULL;
