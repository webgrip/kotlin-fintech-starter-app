create table if not exists payments (
    id uuid primary key,
    debtor_account_id uuid not null,
    creditor_account_id uuid not null,
    amount numeric(19, 4) not null,
    currency varchar(3) not null,
    status varchar(32) not null,
    idempotency_key varchar(128) not null unique,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    constraint payments_positive_amount check (amount > 0),
    constraint payments_distinct_accounts check (debtor_account_id <> creditor_account_id)
);

create index if not exists idx_payments_created_at on payments (created_at);
create index if not exists idx_payments_debtor_account_id on payments (debtor_account_id);
create index if not exists idx_payments_creditor_account_id on payments (creditor_account_id);

create table if not exists ledger_entries (
    id uuid primary key,
    payment_id uuid not null references payments(id),
    account_id uuid not null,
    amount numeric(19, 4) not null,
    currency varchar(3) not null,
    direction varchar(16) not null,
    created_at timestamptz not null,
    constraint ledger_entries_positive_amount check (amount > 0),
    constraint ledger_entries_direction check (direction in ('DEBIT', 'CREDIT'))
);

create index if not exists idx_ledger_entries_payment_id on ledger_entries (payment_id);
create index if not exists idx_ledger_entries_account_id on ledger_entries (account_id);
create index if not exists idx_ledger_entries_created_at on ledger_entries (created_at);