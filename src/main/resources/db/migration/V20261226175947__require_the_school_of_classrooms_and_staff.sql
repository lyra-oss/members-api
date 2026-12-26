-- Every classroom and every member of a staff belongs to a school: the application always sets it. New rows have to
-- have it from now on. The rows that are there are checked by the next migration, which doesn't hold the tables. The
-- names are those PostgreSQL gives.
alter table classrooms
    add constraint classrooms_school_id_not_null not null school_id not valid;
alter table staff_members
    add constraint staff_members_school_id_not_null not null school_id not valid;
