-- Example domain: notes owned by a user, with a cover image (media collection "cover").
create table notes (
    id         uuid primary key,
    owner_id   uuid         not null references users (id) on delete cascade,
    title      varchar(200) not null,
    content    text         not null default '',
    created_at timestamptz  not null,
    updated_at timestamptz  not null
);
create index notes_owner_created_idx on notes (owner_id, created_at desc);
