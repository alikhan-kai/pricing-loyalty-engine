-- Неизменяемый журнал финансовых проводок двойной записи (Double-Entry Ledger)
CREATE TABLE IF NOT EXISTS ledger_entries (
    id              BIGSERIAL PRIMARY KEY,
    transaction_id  UUID           NOT NULL,
    entry_type      VARCHAR(16)    NOT NULL, -- DEBIT / CREDIT
    account_type    VARCHAR(32)    NOT NULL, -- CLIENT_PAYMENT / MERCHANT_PAYOUT / BANK_COMMISSION / MARKETING_BUDGET / CLIENT_BONUS
    account_id      BIGINT         NOT NULL,
    amount          NUMERIC(19, 2) NOT NULL,
    currency        VARCHAR(8)     NOT NULL DEFAULT 'KZT',
    campaign_code   VARCHAR(64),
    trace_id        VARCHAR(64),
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ledger_entries_tx_id ON ledger_entries (transaction_id);
CREATE INDEX IF NOT EXISTS idx_ledger_entries_account ON ledger_entries (account_type, account_id);

-- Агрегированный бухгалтерский баланс мерчантов Kaspi Pay
CREATE TABLE IF NOT EXISTS merchant_balances (
    merchant_id         BIGINT PRIMARY KEY,
    total_volume        NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    total_commission    NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    net_payout_balance  NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- Бонусные счета клиентов (1 бонус = 1 KZT, несгораемые)
CREATE TABLE IF NOT EXISTS bonus_accounts (
    user_id     BIGINT PRIMARY KEY,
    balance     NUMERIC(19, 0) NOT NULL DEFAULT 0,
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);
