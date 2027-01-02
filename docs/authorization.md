# Authorization

The API is an OAuth2 resource server for the JWT access tokens of [Auth0](https://auth0.com/), whose tenant
is defined in `infra/auth0` (see [Infrastructure](infrastructure.md)).

## Permissions and roles

The code owns the permissions: the `@OAuthScope` list of `OpenApiSecurityConfiguration` names and describes each one,
and `scripts/generate-api-artifacts.sh` writes them to [`security/permissions.json`](../security/permissions.json), which
is protected like the other generated files. Which of them each role holds is in
[`infra/auth0/access-model.yaml`](../infra/auth0/access-model.yaml). The tenant is provisioned from both. A user's token carries
the permissions of their roles in its `permissions` claim, whatever the client asks for, and each endpoint requires
them as `SCOPE_*` authorities. The use case behind the endpoint requires them again (`Permission`), so that no other
way in can skip them:

| Resource   | Create              | Read              | Update              | Delete              |
|------------|---------------------|-------------------|---------------------|---------------------|
| Parents    | `parents.create`    | `parents.read`    | `parents.update`    | `parents.delete`    |
| Kids       | `kids.create`       | `kids.read`       | `kids.update`       | `kids.delete`       |
| Schools    | `schools.create`    | `schools.read`    | `schools.update`    | `schools.delete`    |
| Teachers   | `teachers.create`   | `teachers.read`   | `teachers.update`   | `teachers.delete`   |
| Classrooms | `classrooms.create` | `classrooms.read` | `classrooms.update` | `classrooms.delete` |
| Adults     |                     | `adults.read`     | `adults.update`     |                     |

`classrooms.update` also gates the classroom's teaching-staff and roster endpoints (adding and removing teachers and kids,
setting and removing the tutor), `parents.update` gates binding an existing kid to a parent (`PUT /parents/{id}/kids/{kidId}`),
`teachers.update` gates a school's staff (`PUT` and `DELETE /schools/{id}/teachers/{teacherId}`), and `adults.update`
gates granting and revoking the parent and teacher roles. Listing parents takes `parents.read` and `adults.read`.

Beyond permissions, *which* records a caller may read or update depends on who they are. The policies read only one
role from the token, `admin` (its `https://lyra.edu/roles` claim is mapped to `ROLE_*` authorities). Being a parent or a
teacher is the application's own data, read through the caller's id, so no policy trusts the token for it. The Auth0
roles `parent` and `teacher` exist to grant permissions; the sign-up work will keep them in step with the database
(see the `@planned` scenarios in `src/test/resources/edu/lyra/members/api/adult/sign-up.feature`):

| Role      | Entitlement                                                                                                                                                                                                                                                                                                                                                                    |
|-----------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `admin`   | Full access: anything below, plus creating, changing and deleting schools, appointing directors, administering people and listing parents.                                                                                                                                                                                                                                     |
| `parent`  | Can read and change only their own account and their own kids, and register or delete those kids. Only an admin hands a kid over to another parent.                                                                                                                                                                                                                            |
| `teacher` | Can list the kids of the classrooms they teach or tutor (`GET /schools/{schoolId}/classrooms/{classroomId}/kids`). As a classroom's **tutor**, can also update those kids, enroll and remove them, change the classroom and manage its teaching staff. Can read every teacher, change only their own teacher account, join a school while they have none, and leave their own. |

`GET /kids` lists the caller's own children, so someone who is both a parent and a teacher finds their pupils through
the classroom, not there. An admin gets every kid.

`teachers.read` shows a teacher's name to whoever holds it, but their **e-mail address** only to an admin and to whoever
the application has as a teacher, also one who is a parent too. To anybody else, a parent or a consumer, the teacher
lists and `GET /teachers/{id}` have no `mail`, and `sort=mail` is a `400` (`TeacherMailVisibility`).

A scope alone is not enough to register a kid or to use an account at `/parents` or `/teachers`, not even the caller's
own: the application must also have the caller as a parent or as a teacher, whatever the token says. A caller who is not
one yet registers with `POST /parents` or `POST /teachers`, which takes only the permission. Someone who gave a role up
can register for it again; someone who lost it to an admin cannot, and needs an admin to give it back
(`PUT /adults/{id}/parent`, `PUT /adults/{id}/teacher`).

A school may have a **director**: a member of its staff, appointed and removed by an admin
(`PUT /schools/{id}/director/{teacherId}`, `DELETE /schools/{id}/director`). With the permissions of a teacher, the
director runs that school: they take in teachers who have no school, remove its staff, create, manage and delete its
classrooms, and read, enroll and remove its pupils. Only they and an admin create or delete classrooms. They cannot
edit or delete a kid, move a teacher from another school, or change the school itself.

Moving a kid who is already in a classroom takes those rights over both classrooms, so nobody but an admin can take a
pupil from someone else's.

## Applications that call on their own behalf

A system with no person behind it (a report, a timetable tool) logs in with the client credentials grant. Each one is
a *consumer*: its own Auth0 application, secret and grant, so it can be followed and cut off alone. None exists until
it is listed in the `consumers` input of the deployment (`infra/auth0/deployments.tfdeploy.hcl`):

```hcl
consumers = {
  timetable = {
    description = "The timetable tool"
    permissions = ["classrooms.read", "schools.read"]
    school      = "3f0c1b9e-8d4a-4c6e-9b2f-5a7d1e0c4b21" # the school's id, from GET /schools
  }
}
```

A consumer's token names no person (it has no `https://lyra.edu/id` claim), so it is nobody's administrator, parent or
teacher: policies refuse it, and so does `GET /kids`. It can only be granted what
[`access-model.yaml`](../infra/auth0/access-model.yaml) lists under `consumers`, which are reads that no policy guards: its
school, with its classrooms and its teachers, by name and **without their e-mail addresses**. Terraform refuses any
other permission, and `ConsumerAccessRulesTest` refuses to list one whose use cases write or ask a policy.

**A consumer reads one school, its own.** Terraform writes the school on the application, an Auth0 Action puts it in the
`https://lyra.edu/school` claim of each token (`actions/credentials-exchange.js`), and the services answer only with that
school: another one is not found and is in no list. A token with no such claim reads no school at all. A system that
needs several schools is one consumer for each. `ConsumerAccessRulesTest` fails on a read, open to a consumer, that
does not ask for this limit.

After the apply, give the consumer its client ID (the `consumer_client_ids` output) and the secret, read in the Auth0
dashboard under *Applications*. It asks `https://<tenant>/oauth/token` for the audience
`https://api.lyra.edu/members`, and keeps the token until it expires.

The application records who called: the logs carry `client.id` beside `user.id`, and a row that a consumer
created or changed would name it as `client:<client ID>`.

## Security events

The log says who was refused, who was given or lost a role, a teaching assignment or a kid, and what was deleted
([OWASP ASVS 5.0, V16.3](https://github.com/OWASP/ASVS/tree/master/5.0)). Each entry starts with `Security event:` and
names ids alone, never a name or a mail. `by` is the caller: a person's id, `client:<client ID>` for an application, or
`-` for nobody.

| Event             | When                                                                        |
|-------------------|-----------------------------------------------------------------------------|
| `request-refused` | A request is answered `401` or `403`: method, route and the ids in its path |
| `role-granted`    | Somebody gets one of the roles below                                        |
| `role-removed`    | Somebody loses one                                                          |
| `deleted`         | A kid, a school or a classroom is deleted                                   |

A role entry has the `role`, the `person` and, in `over`, the id of what the role is about:

| `role`              | `over`           | Who the person is                  |
|---------------------|------------------|------------------------------------|
| `PARENT`            | `-`              | A parent                           |
| `PARENT`            | A kid's id       | The parent of that kid             |
| `TEACHER`           | `-`              | A teacher                          |
| `SCHOOL_TEACHER`    | A school's id    | On the staff of that school        |
| `CLASSROOM_TEACHER` | A classroom's id | On that classroom's teaching staff |
| `DIRECTOR`          | A school's id    | The director of that school        |
| `TUTOR`             | A classroom's id | The tutor of that classroom        |

Deleting a kid or a classroom also writes `role-removed` for who had a role over it.

A change is written once the database keeps it (`SecurityEvents`), so one that is rolled back or run again leaves no
false entry. A new use case that gives, takes or deletes calls `SecurityEvents`. An entry point that is not HTTP has to
write its own refusals.

The path of a request is whatever the caller typed, so the entry keeps only the ids in it, and the route only if the
request got as far as matching one: a `401` usually has none.
