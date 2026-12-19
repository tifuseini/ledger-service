CREATE TABLE IF NOT EXISTS idempotency_keys (
    idempotency_key VARCHAR(100) PRIMARY KEY,
    fingerprint     VARCHAR(100) NOT NULL ,
    transfer_id     UUID         NOT NULL REFERENCES transfers (id),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
)