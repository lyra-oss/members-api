-- The lists of parents and of teachers read a page without the other adults. Built concurrently, so that nobody
-- waits to write meanwhile; a build that failed leaves an invalid index, which the next run drops first.
drop index concurrently if exists IDX_ADULTS_PARENT;
create index concurrently if not exists IDX_ADULTS_PARENT
    on adults (parent, name, surname, id);
drop index concurrently if exists IDX_ADULTS_TEACHER;
create index concurrently if not exists IDX_ADULTS_TEACHER
    on adults (teacher, name, surname, id);
