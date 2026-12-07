-- Media library (spatie/laravel-medialibrary style): polymorphic owner, named collections.
create table media (
    id                uuid primary key,
    owner_type        varchar(64)  not null,
    owner_id          uuid         not null,
    collection        varchar(64)  not null,
    storage_key       varchar(512) not null,
    file_name         varchar(255) not null,
    mime_type         varchar(127) not null,
    size              bigint       not null,
    status            varchar(16)  not null,
    custom_properties jsonb        not null default '{}'::jsonb,
    position          int          not null default 0,
    created_at        timestamptz  not null
);
create index media_owner_idx on media (owner_type, owner_id, collection);
create index media_pending_idx on media (created_at) where status = 'PENDING';
