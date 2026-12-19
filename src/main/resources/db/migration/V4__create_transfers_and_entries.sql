CREATE TABLE transfers (
                           id          UUID           PRIMARY KEY,
                           currency    VARCHAR(3)     NOT NULL,
                           amount      NUMERIC(19, 4) NOT NULL CHECK (amount > 0),
                           created_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE TABLE entries (
                         id           UUID           PRIMARY KEY,
                         transfer_id  UUID           NOT NULL REFERENCES transfers (id),
                         account_id   UUID           NOT NULL REFERENCES accounts (id),
                         amount       NUMERIC(19, 4) NOT NULL CHECK (amount <> 0),
                         created_at   TIMESTAMPTZ    NOT NULL DEFAULT now()
);

-- postgres doesn't index foreign key columns on its own
CREATE INDEX entries_transfer_id_idx ON entries (transfer_id);
CREATE INDEX entries_account_id_idx ON entries (account_id);
