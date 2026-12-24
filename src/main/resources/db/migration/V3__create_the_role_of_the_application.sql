-- The account the application logs in as on AWS, apart from the one that owns the tables and runs the migrations. It
-- can use the rows of every table and change none of the tables. It has no password: on RDS, where the role rds_iam
-- exists, IAM vouches for it, and anywhere else nobody can log in as it until somebody gives it one.
-- A role belongs to the server and not to one database, so it can be there already.
do $$
begin
    if not exists (select from pg_roles where rolname = 'members_api') then
        create role members_api login;
    end if;
    if exists (select from pg_roles where rolname = 'rds_iam') then
        grant rds_iam to members_api;
    end if;
end
$$;

grant usage on schema public to members_api;
grant select, insert, update, delete on all tables in schema public to members_api;
-- The tables that later migrations create.
alter default privileges in schema public grant select, insert, update, delete on tables to members_api;

-- The application only reads which migrations ran.
revoke insert, update, delete on flyway_schema_history from members_api;
