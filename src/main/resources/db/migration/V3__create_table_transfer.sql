-- Transfer
CREATE TABLE transfer (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    source_account_id   UUID            NOT NULL
        REFERENCES account (id),
    target_account_id   UUID            NOT NULL
        REFERENCES account (id),
    amount              NUMERIC(15,2)   NOT NULL
        CONSTRAINT ck_transfer_amount_positive CHECK (amount > 0),
    status              VARCHAR(20)     NOT NULL DEFAULT 'COMPLETED'
        CONSTRAINT ck_transfer_status CHECK (status IN ('COMPLETED', 'REVERSED')),
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_transfer_diff_accounts CHECK (source_account_id <> target_account_id)
);

CREATE INDEX idx_transfer_source ON transfer (source_account_id);
CREATE INDEX idx_transfer_target ON transfer (target_account_id);

-- Circular FKs: transaction -> transfer and transaction -> transaction
ALTER TABLE transaction
    ADD CONSTRAINT fk_transaction_transfer
    FOREIGN KEY (transfer_id) REFERENCES transfer (id);

ALTER TABLE transaction
    ADD CONSTRAINT fk_transaction_reversed
    FOREIGN KEY (reversed_transaction_id) REFERENCES transaction (id);
