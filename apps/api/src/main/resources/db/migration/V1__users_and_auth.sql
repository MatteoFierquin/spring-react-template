-- Users, roles and authentication (sessions per device, opaque tokens stored hashed).

create table users (
    id                  uuid primary key,
    email               varchar(320) not null,
    name                varchar(255) not null,
    password_hash       varchar(255) not null,
    email_verified_at   timestamptz,
    totp_secret         varchar(255),          -- AES-GCM encrypted
    totp_enabled_at     timestamptz,
    totp_last_used_step bigint,                -- blocks TOTP code replay
    locale              varchar(16)  not null default 'fr',
    timezone            varchar(64)  not null default 'UTC',
    created_at          timestamptz  not null,
    updated_at          timestamptz  not null,
    constraint users_email_lowercase check (email = lower(email))
);
create unique index users_email_uk on users (email);

create table user_roles (
    user_id uuid        not null references users (id) on delete cascade,
    role    varchar(32) not null,
    primary key (user_id, role)
);

create table auth_sessions (
    id                  uuid primary key,
    user_id             uuid         not null references users (id) on delete cascade,
    device_name         varchar(255),
    platform            varchar(16)  not null,
    created_at          timestamptz  not null,
    last_used_at        timestamptz  not null,
    absolute_expires_at timestamptz,
    revoked_at          timestamptz,
    revoked_reason      varchar(32)
);
create index auth_sessions_user_idx on auth_sessions (user_id);

create table auth_tokens (
    id                uuid primary key,
    session_id        uuid        not null references auth_sessions (id) on delete cascade,
    type              varchar(16) not null,
    token_hash        varchar(64) not null,
    expires_at        timestamptz not null,
    used_at           timestamptz,
    successor_payload bytea,      -- new pair, encrypted with a key derived from this (refresh) token
    created_at        timestamptz not null
);
create unique index auth_tokens_hash_uk on auth_tokens (token_hash);
create index auth_tokens_session_idx on auth_tokens (session_id);
create index auth_tokens_expires_idx on auth_tokens (expires_at);

create table password_reset_tokens (
    id         uuid primary key,
    user_id    uuid        not null references users (id) on delete cascade,
    token_hash varchar(64) not null unique,
    expires_at timestamptz not null,
    used_at    timestamptz,
    created_at timestamptz not null
);

create table email_verification_tokens (
    id         uuid primary key,
    user_id    uuid        not null references users (id) on delete cascade,
    token_hash varchar(64) not null unique,
    expires_at timestamptz not null,
    used_at    timestamptz,
    created_at timestamptz not null
);

create table two_factor_challenges (
    id          uuid primary key,
    user_id     uuid        not null references users (id) on delete cascade,
    token_hash  varchar(64) not null unique,
    device_name varchar(255),
    platform    varchar(16) not null,
    attempts    int         not null default 0,
    expires_at  timestamptz not null,
    created_at  timestamptz not null
);

create table totp_recovery_codes (
    id         uuid primary key,
    user_id    uuid        not null references users (id) on delete cascade,
    code_hash  varchar(64) not null,
    used_at    timestamptz,
    created_at timestamptz not null
);
create index totp_recovery_codes_user_idx on totp_recovery_codes (user_id);

-- ShedLock (one row per scheduled task).
create table shedlock (
    name       varchar(64)  not null primary key,
    lock_until timestamptz  not null,
    locked_at  timestamptz  not null,
    locked_by  varchar(255) not null
);
