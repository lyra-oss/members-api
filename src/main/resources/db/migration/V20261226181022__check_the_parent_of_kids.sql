-- Apart from the migration that adds it: reading every row takes time, and this lock lets the application read and
-- write meanwhile.
alter table kids validate constraint kids_parent_id_not_null;
