# StarWallet — Modelo de Dados

## Dicionário de Dados

---

### `account`

Representa uma conta/carteira digital de um usuário.

| Coluna | Tipo | Nulo | Default | Descrição |
|:---|:---|:---:|:---|:---|
| `id` | `BIGSERIAL` (PK) | ✗ | auto | Identificador único da conta |
| `holder_name` | `VARCHAR(255)` | ✗ | — | Nome do titular da conta |
| `balance` | `NUMERIC(15,2)` | ✗ | `0.00` | Saldo disponível (≥ 0). Atualizado a cada transação. Protegido via `SELECT FOR UPDATE` (RN02, Controle de Concorrência) |
| `status` | `VARCHAR(20)` | ✗ | `'ACTIVE'` | Estado da conta: `ACTIVE` ou `BLOCKED` |
| `created_at` | `TIMESTAMPTZ` | ✗ | `NOW()` | Data/hora de criação |
| `updated_at` | `TIMESTAMPTZ` | ✗ | `NOW()` | Data/hora da última atualização |

---

### `transaction`

Linha do ledger (livro-razão). Imutável após inserção (RN01). Cada registro representa um evento financeiro unitário.

| Coluna | Tipo | Nulo | Default | Descrição |
|:---|:---|:---:|:---|:---|
| `id` | `BIGSERIAL` (PK) | ✗ | auto | Identificador único da transação |
| `account_id` | `BIGINT` (FK → `account`) | ✗ | — | Conta afetada pela transação |
| `type` | `VARCHAR(20)` | ✗ | — | Tipo: `DEPOSIT`, `WITHDRAWAL`, `TRANSFER_IN`, `TRANSFER_OUT`, `REVERSAL` |
| `amount` | `NUMERIC(15,2)` | ✗ | — | Valor da operação (sempre > 0) |
| `balance_after` | `NUMERIC(15,2)` | ✗ | — | Saldo da conta imediatamente após esta transação |
| `transfer_id` | `BIGINT` (FK → `transfer`) | ✓ | `NULL` | Referência à transferência (somente para `TRANSFER_IN`/`TRANSFER_OUT`) |
| `description` | `VARCHAR(500)` | ✓ | `NULL` | Descrição opcional da operação |
| `created_at` | `TIMESTAMPTZ` | ✗ | `NOW()` | Data/hora do registro |

---

### `transfer`

Operação composta que liga débito (origem) e crédito (destino) como unidade atômica (RN03).

| Coluna | Tipo | Nulo | Default | Descrição |
|:---|:---|:---:|:---|:---|
| `id` | `BIGSERIAL` (PK) | ✗ | auto | Identificador único da transferência |
| `source_account_id` | `BIGINT` (FK → `account`) | ✗ | — | Conta de origem (debita) |
| `target_account_id` | `BIGINT` (FK → `account`) | ✗ | — | Conta de destino (credita) |
| `amount` | `NUMERIC(15,2)` | ✗ | — | Valor transferido (> 0) |
| `status` | `VARCHAR(20)` | ✗ | `'COMPLETED'` | Status: `COMPLETED` ou `REVERSED` |
| `created_at` | `TIMESTAMPTZ` | ✗ | `NOW()` | Data/hora da transferência |

> **Constraint:** `source_account_id ≠ target_account_id`

---

### `idempotency_key`

Armazena chaves de idempotência para evitar reprocessamento de requisições duplicadas (RN04).

| Coluna | Tipo | Nulo | Default | Descrição |
|:---|:---|:---:|:---|:---|
| `id` | `BIGSERIAL` (PK) | ✗ | auto | Identificador interno |
| `key` | `UUID` | ✗ | — | Valor do header `X-Idempotency-Key` |
| `operation` | `VARCHAR(30)` | ✗ | — | Tipo de operação: `DEPOSIT`, `WITHDRAWAL`, `TRANSFER` |
| `resource_id` | `BIGINT` | ✗ | — | ID do recurso criado (transaction ou transfer) |
| `response_status` | `SMALLINT` | ✗ | — | HTTP status retornado na resposta original |
| `response_body` | `JSONB` | ✓ | `NULL` | Corpo da resposta original serializado |
| `created_at` | `TIMESTAMPTZ` | ✗ | `NOW()` | Data/hora do registro |

> **Unique:** `(key, operation)` — garante idempotência por operação.

---

## Diagrama Entidade-Relacionamento

```mermaid
erDiagram
    account {
        BIGSERIAL id PK
        VARCHAR holder_name
        NUMERIC balance
        VARCHAR status
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    transaction {
        BIGSERIAL id PK
        BIGINT account_id FK
        VARCHAR type
        NUMERIC amount
        NUMERIC balance_after
        BIGINT transfer_id FK
        VARCHAR description
        TIMESTAMPTZ created_at
    }

    transfer {
        BIGSERIAL id PK
        BIGINT source_account_id FK
        BIGINT target_account_id FK
        NUMERIC amount
        VARCHAR status
        TIMESTAMPTZ created_at
    }

    idempotency_key {
        BIGSERIAL id PK
        UUID key
        VARCHAR operation
        BIGINT resource_id
        SMALLINT response_status
        JSONB response_body
        TIMESTAMPTZ created_at
    }

    account ||--o{ transaction : "possui"
    account ||--o{ transfer : "origem"
    account ||--o{ transfer : "destino"
    transfer ||--|{ transaction : "gera"
```

---

## Mapeamento Regras de Negócio → Modelo

| Regra | Implementação no Modelo |
|:---|:---|
| **RN01** – Imutabilidade | Tabela `transaction` é append-only. Estornos são novas linhas com `type = 'REVERSAL'` |
| **RN02** – Saldo ≥ 0 | `CHECK (balance >= 0)` na `account`. Lock pessimista (`SELECT FOR UPDATE`) na aplicação |
| **RN03** – Atomicidade P2P | Tabela `transfer` vincula par de transações. Aplicação usa transação DB única |
| **RN04** – Idempotência | Tabela `idempotency_key` com `UNIQUE (key, operation)` |
| **RN05** – Precisão monetária | Todos valores financeiros: `NUMERIC(15,2)` |
