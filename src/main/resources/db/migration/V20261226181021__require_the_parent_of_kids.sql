-- Every kid has a parent: the application always sets it. New rows have to have it from now on. The rows that are there
-- are checked by the next migration, which doesn't hold the table. The name is the one PostgreSQL gives.
alter table kids
    add constraint kids_parent_id_not_null not null parent_id not valid;
