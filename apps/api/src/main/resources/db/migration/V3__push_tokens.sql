-- Expo push tokens, one row per device token.
create table push_tokens (
    id         uuid primary key,
    user_id    uuid         not null references users (id) on delete cascade,
    token      varchar(255) not null unique,
    platform   varchar(16)  not null,
    created_at timestamptz  not null,
    updated_at timestamptz  not null
);
create index push_tokens_user_idx on push_tokens (user_id);
