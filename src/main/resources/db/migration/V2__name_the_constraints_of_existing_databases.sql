-- Gives the constraints of a database that Hibernate created (before the entities named them) the names the
-- entities use now. Each constraint is found by its table, its columns and, for a foreign key, the table it refers
-- to. A database that V1 created already has these names, so nothing changes there.
do $$
declare
    wanted  record;
    current text;
begin
    for wanted in
        select *
          from (values ('adults',             'u', '{email}',                       null,         'uk_adults_email'),
                       ('classrooms',         'u', '{school_id,course,group_name}', null,
                        'uk_classrooms_school_course_group'),
                       ('kids',               'u', '{parent_id,name,birthdate}',    null,
                        'uk_kids_parent_name_birthdate'),
                       ('classroom_teachers', 'f', '{classroom_id}',                'classrooms',
                        'fk_classroom_teachers_classroom'),
                       ('classrooms',         'f', '{school_id}',                   'schools',
                        'fk_classrooms_school'),
                       ('staff_members',      'f', '{school_id}',                   'schools',
                        'fk_staff_members_school'))
               as w(table_name, kind, columns, refers_to, name)
    loop
        select k.conname
          into current
          from pg_constraint k
         where k.conrelid = to_regclass('public.' || wanted.table_name)
           and k.contype = wanted.kind::"char"
           and k.confrelid = coalesce(to_regclass('public.' || wanted.refers_to), 0)
           and array(select a.attname::text
                       from unnest(k.conkey) with ordinality as c(attnum, position)
                       join pg_attribute a on a.attrelid = k.conrelid and a.attnum = c.attnum
                      order by c.position) = wanted.columns::text[];
        if current is null then
            raise exception 'Table % has no % constraint on %', wanted.table_name, wanted.kind, wanted.columns;
        elsif current <> wanted.name then
            execute format('alter table %I rename constraint %I to %I', wanted.table_name, current, wanted.name);
        end if;
    end loop;
end
$$;
