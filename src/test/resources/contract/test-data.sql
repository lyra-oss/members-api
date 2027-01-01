-- What ApiContractTest finds in the database: enough of everything for each operation to succeed, some that is linked
-- to something else (so that removing it is refused) and some that is not. The ids are the same in every run.

-- Schools 21 to 40 have no classroom.
insert into schools (id, created_by, created_date, optlock, name, name_order)
select md5('school ' || i)::uuid, 'test', now(), 0, 'School ' || i, 'school ' || i
from generate_series(1, 40) i;

-- 1 to 50 are teachers, and 31 to 80 parents.
insert into adults (id, created_by, created_date, optlock, email, email_order, name, name_order,
                    surname, surname_order, teacher, parent)
select md5('adult ' || i)::uuid, 'test', now(), 0, 'adult' || i || '@example.com', 'adult' || i || '@example.com',
       'Name ' || i, 'name ' || i, 'Surname', 'surname', i <= 50, i > 30
from generate_series(1, 80) i;

-- Teachers 41 to 50 are at no school, and those from 21 on teach no classroom.
insert into staff_members (id, created_by, created_date, optlock, school_id)
select md5('adult ' || i)::uuid, 'test', now(), 0, md5('school ' || i)::uuid
from generate_series(1, 40) i;

-- Two classrooms at each of the first 20 schools. The first one has a teacher.
insert into classrooms (id, created_by, created_date, optlock, course, group_name, school_id)
select md5('classroom ' || i)::uuid, 'test', now(), 0, 1 + i % 6, 'A', md5('school ' || 1 + (i - 1) % 20)::uuid
from generate_series(1, 40) i;

insert into classroom_teachers (classroom_id, teacher_id)
select md5('classroom ' || i)::uuid, md5('adult ' || i)::uuid
from generate_series(1, 20) i;

-- Kids 21 to 40 are in no classroom, and parents 71 to 80 have no kid.
insert into kids (id, created_by, created_date, optlock, birthdate, name, name_order,
                  surname, surname_order, parent_id, classroom_id)
select md5('kid ' || i)::uuid, 'test', now(), 0, date '2018-01-01' + i, 'Kid ' || i, 'kid ' || i, 'Surname', 'surname',
       md5('adult ' || 30 + i)::uuid, case when i <= 20 then md5('classroom ' || i)::uuid end
from generate_series(1, 40) i;

-- The ids of the specification's examples (ApiExamples), which the tool tries first. Nothing is linked to them.
insert into schools (id, created_by, created_date, optlock, name, name_order)
values ('3f6c1a52-8a0e-4d0b-9c1e-5b7a2f4d6e10', 'test', now(), 0, 'Example', 'example');

insert into adults (id, created_by, created_date, optlock, email, email_order, name, name_order,
                    surname, surname_order, teacher, parent)
values ('9d2b7e44-1c3f-4a58-b6a1-0e8f5c2d7a31', 'test', now(), 0, 'teacher@example.com',
        'teacher@example.com', 'Example', 'example', 'Teacher', 'teacher', true, false),
       ('c4a81f07-6e2d-4b93-8d15-7a3e9b0c1f62', 'test', now(), 0, 'parent@example.com',
        'parent@example.com', 'Example', 'example', 'Parent', 'parent', false, true);

insert into classrooms (id, created_by, created_date, optlock, course, group_name, school_id)
values ('5a9e2d18-0b7c-4f31-9e64-8c1a3d7b5f90', 'test', now(), 0, 1, 'Z', md5('school 1')::uuid);

insert into kids (id, created_by, created_date, optlock, birthdate, name, name_order,
                  surname, surname_order, parent_id)
values ('e7105b3a-2f94-4c6d-a8b0-1d5e3c9f7a24', 'test', now(), 0, date '2018-01-01', 'Example', 'example', 'Kid', 'kid',
        md5('adult 31')::uuid);
