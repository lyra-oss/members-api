-- The tables of the application, on Aurora DSQL and on PostgreSQL. DSQL takes one change of the schema in each
-- transaction, so every statement commits on its own (flyway.executeInTransaction=false) and can run again after a
-- failure halfway. It builds an index apart from the statement that asks for it: ${async} is "async" there and empty
-- on PostgreSQL, which has no such word.
create table if not exists schools (
    id uuid not null,
    created_by varchar(100) not null,
    created_date timestamp(6) not null,
    last_modified_date timestamp(6),
    updated_by varchar(100),
    optlock integer not null,
    director_id uuid,
    name varchar(100) not null,
    name_order varchar(200) not null,
    primary key (id)
);
create table if not exists adults (
    id uuid not null,
    created_by varchar(100) not null,
    created_date timestamp(6) not null,
    last_modified_date timestamp(6),
    updated_by varchar(100),
    optlock integer not null,
    email varchar(200) not null,
    email_order varchar(200) not null,
    name varchar(100) not null,
    name_order varchar(200) not null,
    parent boolean not null,
    parent_revoked boolean default false not null,
    surname varchar(100) not null,
    surname_order varchar(200) not null,
    teacher boolean not null,
    teacher_revoked boolean default false not null,
    primary key (id),
    constraint UK_ADULTS_EMAIL unique (email)
);
create table if not exists classrooms (
    id uuid not null,
    created_by varchar(100) not null,
    created_date timestamp(6) not null,
    last_modified_date timestamp(6),
    updated_by varchar(100),
    optlock integer not null,
    course integer not null,
    group_name varchar(1) not null,
    tutor_id uuid,
    school_id uuid not null,
    primary key (id),
    constraint UK_CLASSROOMS_SCHOOL_COURSE_GROUP unique (school_id, course, group_name),
    constraint FK_CLASSROOMS_SCHOOL foreign key (school_id) references schools
);
create table if not exists classroom_teachers (
    classroom_id uuid not null,
    teacher_id uuid not null,
    primary key (classroom_id, teacher_id),
    constraint FK_CLASSROOM_TEACHERS_CLASSROOM foreign key (classroom_id) references classrooms
);
create table if not exists staff_members (
    id uuid not null,
    created_by varchar(100) not null,
    created_date timestamp(6) not null,
    last_modified_date timestamp(6),
    updated_by varchar(100),
    optlock integer not null,
    school_id uuid not null,
    primary key (id),
    constraint FK_STAFF_MEMBERS_SCHOOL foreign key (school_id) references schools
);
create table if not exists kids (
    id uuid not null,
    created_by varchar(100) not null,
    created_date timestamp(6) not null,
    last_modified_date timestamp(6),
    updated_by varchar(100),
    optlock integer not null,
    birthdate date not null,
    classroom_id uuid,
    name varchar(100) not null,
    name_order varchar(200) not null,
    parent_id uuid not null,
    surname varchar(100) not null,
    surname_order varchar(200) not null,
    primary key (id),
    constraint UK_KIDS_PARENT_NAME_BIRTHDATE unique (parent_id, name, birthdate)
);
create index ${async} if not exists IDX_CLASSROOM_TEACHERS_TEACHER_ID on classroom_teachers (teacher_id);
create index ${async} if not exists IDX_CLASSROOMS_TUTOR_ID on classrooms (tutor_id);
create index ${async} if not exists IDX_KIDS_CLASSROOM_ID on kids (classroom_id);
create index ${async} if not exists IDX_STAFF_MEMBERS_SCHOOL_ID on staff_members (school_id);
create index ${async} if not exists IDX_ADULTS_PARENT on adults (parent, name_order, surname_order);
create index ${async} if not exists IDX_ADULTS_TEACHER on adults (teacher, name_order, surname_order);
