create table adults (
    id uuid not null,
    created_by varchar(100) not null,
    created_date timestamp(6) not null,
    last_modified_date timestamp(6),
    updated_by varchar(100),
    optlock integer not null,
    email varchar(200) not null,
    name varchar(100) not null,
    parent boolean not null,
    surname varchar(100) not null,
    teacher boolean not null,
    primary key (id)
);

create table classroom_teachers (
    classroom_id uuid not null,
    teacher_id uuid not null,
    primary key (classroom_id, teacher_id)
);

create table classrooms (
    id uuid not null,
    created_by varchar(100) not null,
    created_date timestamp(6) not null,
    last_modified_date timestamp(6),
    updated_by varchar(100),
    optlock integer not null,
    course integer not null,
    group_name varchar(1) not null,
    tutor_id uuid,
    school_id uuid,
    primary key (id)
);

create table kids (
    id uuid not null,
    created_by varchar(100) not null,
    created_date timestamp(6) not null,
    last_modified_date timestamp(6),
    updated_by varchar(100),
    optlock integer not null,
    birthdate date not null,
    classroom_id uuid,
    name varchar(100) not null,
    parent_id uuid,
    surname varchar(100) not null,
    primary key (id)
);

create table schools (
    id uuid not null,
    created_by varchar(100) not null,
    created_date timestamp(6) not null,
    last_modified_date timestamp(6),
    updated_by varchar(100),
    optlock integer not null,
    director_id uuid,
    name varchar(100) not null,
    primary key (id)
);

create table staff_members (
    id uuid not null,
    created_by varchar(100) not null,
    created_date timestamp(6) not null,
    last_modified_date timestamp(6),
    updated_by varchar(100),
    optlock integer not null,
    school_id uuid,
    primary key (id)
);
alter table if exists adults
   add constraint UK_ADULTS_EMAIL unique (email);

create index IDX_CLASSROOM_TEACHERS_TEACHER_ID
   on classroom_teachers (teacher_id);

create index IDX_CLASSROOMS_TUTOR_ID
   on classrooms (tutor_id);
alter table if exists classrooms
   add constraint UK_CLASSROOMS_SCHOOL_COURSE_GROUP unique (school_id, course, group_name);

create index IDX_KIDS_CLASSROOM_ID
   on kids (classroom_id);
alter table if exists kids
   add constraint UK_KIDS_PARENT_NAME_BIRTHDATE unique (parent_id, name, birthdate);

create index IDX_STAFF_MEMBERS_SCHOOL_ID
   on staff_members (school_id);

alter table if exists classroom_teachers
   add constraint FK_CLASSROOM_TEACHERS_CLASSROOM
   foreign key (classroom_id)
   references classrooms;

alter table if exists classrooms
   add constraint FK_CLASSROOMS_SCHOOL
   foreign key (school_id)
   references schools;

alter table if exists staff_members
   add constraint FK_STAFF_MEMBERS_SCHOOL
   foreign key (school_id)
   references schools;
