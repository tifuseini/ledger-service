CREATE TABLE IF NOT EXISTS accounts (
    id          UUID            PRIMARY KEY ,
    currency    VARCHAR(3)      NOT NULL CHECK(currency ~ '^[A-Z]{3}$'),
    balance     NUMERIC(19, 4)  NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ     NOT NULL DEFAULT now()
);