-- Transaction
CREATE TABLE transaction (
    id                      UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id              UUID            NOT NULL
        REFERENCES account (id),
    type                    VARCHAR(20)     NOT NULL
        CONSTRAINT ck_transaction_type CHECK (type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER_IN', 'TRANSFER_OUT', 'REVERSAL')),
    amount                  NUMERIC(15,2)   NOT NULL
        CONSTRAINT ck_transaction_amount_positive CHECK (amount > 0),
    balance_after           NUMERIC(15,2)   NOT NULL,
    transfer_id             UUID,
    reversed_transaction_id UUID,
    description             VARCHAR(500),
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_transaction_reversed UNIQUE (reversed_transaction_id)
);

CREATE INDEX idx_transaction_account_id  ON transaction (account_id);
CREATE INDEX idx_transaction_transfer_id ON transaction (transfer_id);
CREATE INDEX idx_transaction_created_at  ON transaction (account_id, created_at);
