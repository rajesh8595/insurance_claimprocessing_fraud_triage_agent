create table claim (
    id              uuid primary key,
    policy_number   varchar(64)  not null,
    claim_type      varchar(64)  not null,
    status          varchar(32)  not null,
    claimed_amount  numeric(14, 2),
    approved_amount numeric(14, 2),
    fraud_score     integer,
    decision        varchar(32),
    summary         text,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null
);

create table claim_document (
    id           uuid primary key,
    claim_id     uuid         not null references claim (id),
    type         varchar(32)  not null,
    file_name    varchar(255) not null,
    content_type varchar(128) not null,
    storage_key  varchar(512) not null
);
create index idx_claim_document_claim on claim_document (claim_id);

-- Every bill ever submitted, for duplicate detection across claims.
create table bill_record (
    id            uuid primary key,
    claim_id      uuid        not null references claim (id),
    provider_name varchar(255),
    bill_number   varchar(128),
    bill_date     date,
    amount        numeric(14, 2),
    fingerprint   varchar(64) not null,
    unique (claim_id, fingerprint)
);
create index idx_bill_record_fingerprint on bill_record (fingerprint);

-- Reference prices for inflated-amount detection. Load the real tariff here.
create table procedure_tariff (
    code        varchar(32) primary key,
    description varchar(255),
    max_amount  numeric(14, 2) not null
);
