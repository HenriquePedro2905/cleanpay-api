CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Account
CREATE TABLE account (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    holder_name     VARCHAR(255)    NOT NULL,
    balance         NUMERIC(15,2)   NOT NULL DEFAULT 0.00
        CONSTRAINT ck_account_balance_non_negative CHECK (balance >= 0),
    status          VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE'
        CONSTRAINT ck_account_status CHECK (status IN ('ACTIVE', 'BLOCKED')),
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ
);

CREATE INDEX idx_account_status ON account (status);
