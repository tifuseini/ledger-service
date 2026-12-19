ALTER TABLE accounts ADD COLUMN type VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER'
    CHECK (type IN ('CUSTOMER', 'SETTLEMENT'));

-- the default only backfills existing rows, new rows must state their type
ALTER TABLE accounts ALTER COLUMN type DROP DEFAULT;

-- customers can't be overdrawn, settlement accounts go negative by design
ALTER TABLE accounts ADD CONSTRAINT accounts_customer_balance_non_negative
    CHECK (type <> 'CUSTOMER' OR balance >= 0);

CREATE UNIQUE INDEX accounts_one_settlement_per_currency
    ON accounts (currency) WHERE type = 'SETTLEMENT';
