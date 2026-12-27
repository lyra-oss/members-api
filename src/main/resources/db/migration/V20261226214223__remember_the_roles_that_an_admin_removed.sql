-- Whoever loses a role to an admin cannot register for it again. The default is for the rows that are there, and for the
-- live versions that don't know the columns yet.
alter table adults
    add column parent_revoked boolean default false not null,
    add column teacher_revoked boolean default false not null;
