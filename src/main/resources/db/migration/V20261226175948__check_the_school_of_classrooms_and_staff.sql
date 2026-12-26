-- Apart from the migration that adds them: reading every row takes time, and this lock lets the application read and
-- write meanwhile.
alter table classrooms validate constraint classrooms_school_id_not_null;
alter table staff_members validate constraint staff_members_school_id_not_null;
