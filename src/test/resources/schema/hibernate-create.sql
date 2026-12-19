
    create table adults (
        optlock integer not null,
        parent boolean not null,
        teacher boolean not null,
        created_date timestamp(6) not null,
        last_modified_date timestamp(6),
        id uuid not null,
        created_by varchar(100) not null,
        name varchar(100) not null,
        surname varchar(100) not null,
        updated_by varchar(100),
        email varchar(200) not null unique,
        primary key (id)
    );

    create table classroom_teachers (
        classroom_id uuid not null,
        teacher_id uuid not null,
        primary key (classroom_id, teacher_id)
    );

    create table classrooms (
        course integer not null,
        group_name varchar(1) not null,
        optlock integer not null,
        created_date timestamp(6) not null,
        last_modified_date timestamp(6),
        id uuid not null,
        school_id uuid,
        tutor_id uuid,
        created_by varchar(100) not null,
        updated_by varchar(100),
        primary key (id),
        unique (school_id, course, group_name)
    );

    create table kids (
        birthdate date not null,
        optlock integer not null,
        created_date timestamp(6) not null,
        last_modified_date timestamp(6),
        classroom_id uuid,
        id uuid not null,
        parent_id uuid,
        created_by varchar(100) not null,
        name varchar(100) not null,
        surname varchar(100) not null,
        updated_by varchar(100),
        primary key (id),
        unique (parent_id, name, birthdate)
    );

    create table schools (
        optlock integer not null,
        created_date timestamp(6) not null,
        last_modified_date timestamp(6),
        director_id uuid,
        id uuid not null,
        created_by varchar(100) not null,
        name varchar(100) not null,
        updated_by varchar(100),
        primary key (id)
    );

    create table staff_members (
        optlock integer not null,
        created_date timestamp(6) not null,
        last_modified_date timestamp(6),
        id uuid not null,
        school_id uuid,
        created_by varchar(100) not null,
        updated_by varchar(100),
        primary key (id)
    );

    create index IDX_CLASSROOM_TEACHERS_TEACHER_ID
       on classroom_teachers (teacher_id);

    create index IDX_CLASSROOMS_TUTOR_ID
       on classrooms (tutor_id);

    create index IDX_KIDS_CLASSROOM_ID
       on kids (classroom_id);

    create index IDX_STAFF_MEMBERS_SCHOOL_ID
       on staff_members (school_id);

    alter table if exists classroom_teachers
       add constraint FKov2nlk9sh1fthgf131e5lm0mr
       foreign key (classroom_id)
       references classrooms;

    alter table if exists classrooms
       add constraint FKstm3c7u1s7l0t42gywsldaani
       foreign key (school_id)
       references schools;

    alter table if exists staff_members
       add constraint FKdgrp11m18lxcq7ujsk7ry6a3w
       foreign key (school_id)
       references schools;
