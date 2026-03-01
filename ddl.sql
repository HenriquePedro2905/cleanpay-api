CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Conta (Account)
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

CREATE TABLE transaction (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id          UUID            NOT NULL
        REFERENCES account (id),
    type                VARCHAR(20)     NOT NULL
        CONSTRAINT ck_transaction_type CHECK (type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER_IN', 'TRANSFER_OUT', 'REVERSAL')),
    amount              NUMERIC(15,2)   NOT NULL
        CONSTRAINT ck_transaction_amount_positive CHECK (amount > 0),
    balance_after       NUMERIC(15,2)   NOT NULL,
    transfer_id         UUID,                       -- FK adicionada após criação da tabela transfer
    reversed_transaction_id UUID,                    -- Transação original que está sendo estornada
    description         VARCHAR(500),
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_transaction_reversed UNIQUE (reversed_transaction_id)
);

CREATE INDEX idx_transaction_account_id   ON transaction (account_id);
CREATE INDEX idx_transaction_transfer_id  ON transaction (transfer_id);
CREATE INDEX idx_transaction_created_at   ON transaction (account_id, created_at);

-- 3. Transferência (Transfer)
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

-- FK circular: transaction.transfer_id -> transfer.id
ALTER TABLE transaction
    ADD CONSTRAINT fk_transaction_transfer
    FOREIGN KEY (transfer_id) REFERENCES transfer (id);

ALTER TABLE transaction
    ADD CONSTRAINT fk_transaction_reversed
    FOREIGN KEY (reversed_transaction_id) REFERENCES transaction (id);


-- 4. Idempotência (Idempotency Key)
CREATE TABLE idempotency_key (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    key                 UUID            NOT NULL,
    transaction          VARCHAR(30)     NOT NULL
        CONSTRAINT ck_idempotency_operation CHECK (transaction IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER')),
    resource_id         UUID,               -- ID da transaction ou transfer resultante
    response_status     INTEGER,   -- HTTP status code retornado
    response_body       JSONB,                      -- corpo da resposta original
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_idempotency_key UNIQUE (key, transaction)
);

CREATE INDEX idx_idempotency_key ON idempotency_key (key);
