-- Idempotency Key
CREATE TABLE idempotency_key (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    key                 UUID            NOT NULL,
    transaction         VARCHAR(30)     NOT NULL
        CONSTRAINT ck_idempotency_operation CHECK (transaction IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER')),
    resource_id         UUID,
    response_status     INTEGER,
    response_body       JSONB,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_idempotency_key UNIQUE (key, transaction)
);

CREATE INDEX idx_idempotency_key ON idempotency_key (key);
