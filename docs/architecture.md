# Architecture

## People and their roles

Everyone is an *adult*, identified by the `https://lyra.edu/id` claim of their token. Being a parent or a teacher is a flag on that adult,
and one adult can be both. The flags decide what someone is eligible for: only a parent can have kids, and only a
teacher can work at a school, tutor a classroom or teach in one. Which school a teacher works at (one at most) belongs
to the school, not to the adult.

`/parents` and `/teachers` are views of the adults holding each flag. Deleting a parent or a teacher only removes that
flag: the account and its other role stay. Removal is refused (`409`) while anything still depends on it:

| To remove                    | First                                                          |
|------------------------------|----------------------------------------------------------------|
| The parent role              | Delete their kids, or hand them over to another parent         |
| The teacher role             | Take them out of every classroom, then out of their school     |
| A teacher from their school  | Take them out of every classroom, and end their directorship   |
| A school                     | Delete its classrooms and remove its staff                     |
| A classroom                  | Take its kids out of it, or move them to another classroom     |


## Modules

A modular monolith, built with [Spring Modulith](https://spring.io/projects/spring-modulith). Each feature module is
a top-level package that could become a service of its own:

| Module   | Owns                                                                           | May use           |
|----------|--------------------------------------------------------------------------------|-------------------|
| `adult`  | Adults and their parent and teacher roles; `/adults`, `/parents`, `/teachers`  | nothing else      |
| `school` | Schools, their staff and classrooms; `/schools`, `/classrooms`                 | `adult`           |
| `kid`    | Kids, whose they are and where they attend; `/kids` and kid links              | `adult`, `school` |

`config` is the shared kernel and `exceptions` the failures every module may report. `ModularityTest` fails on a cycle,
an undeclared dependency or any use of another module's internals. The running application describes the same
structure at `/actuator/modulith`, to any authenticated caller.

## Layers

Inside a module, dependencies only point downwards:

| Package                | Holds                                                                                           |
|------------------------|-------------------------------------------------------------------------------------------------|
| `<module>`             | The public API: the only types other modules may use                                            |
| `<module>.rest`        | Controllers, request and response types, and the `*Adapter` that translates to and from them    |
| `<module>.application` | `*QueryService` and `*CommandService` use cases, the `*ViewRepository` read model, `*Policy`, `*Command`s and `*View`s |
| `<module>.domain`      | JPA entities and their Spring Data repositories                                                 |

The service layer knows no protocol: it takes commands, returns views and does its own authorization, and each service
call is one transaction. `LayerRulesTest` enforces these boundaries, and Checkstyle's `import-control.xml` rejects a
wrong import already at `./mvnw validate`.

Another protocol, or a message consumer, is one more adapter package calling the same services, so every rule of a
request holds there too, whatever that entry point checks by itself:

- **Permission.** Each use case starts with `AuthenticatedPrincipal.requirePermission`, and asks for exactly what its
  endpoint declares.
- **Input.** A `*Command` declares the same constraints as its request record, its service validates it, and its
  module registers it for reflection, without which the native image would find no constraint to check.
- **Lists.** A page holds 2,000 elements at most, and is sorted only by the fields that the list shows.

`UseCaseRulesTest`, `CommandConstraintsTest` and `service-rules.feature` enforce them. An adapter still translates the
failures (`AccessDeniedException`, `ConstraintViolationException`, `InvalidListRequestException` and the `exceptions`
of the modules) into its own protocol's answers, and authenticates its caller.

Commands and queries are separate ([CQRS](https://martinfowler.com/bliki/CQRS.html)), on one database, with a model for
each:

- A `*CommandService` changes: it loads the entities of `domain`, locks what it must and asks the guards. It answers
  with what it wrote itself.
- A `*QueryService` only reads, in a read-only transaction, and asks a `*ViewRepository`, whose queries select the
  `*View`s straight from the database. It loads no entity, changes nothing and locks nothing, so a read replica can
  answer it.

`CqrsRulesTest`, `CqrsReadModelRulesTest` and `CqrsWebRulesTest` enforce it: a query that writes or locks, a command
that reads the read model, and a `GET` that runs a command each fail the build.

A class is public only if another package uses it (`VisibilityRulesTest`, and `TestVisibilityRulesTest` for the
tests).

A resource's use cases are also split by what they change: `Classroom*Service` manages classrooms and
`ClassroomStaff*Service` their teachers and tutor, `School*Service` and `SchoolStaff*Service` do the same for schools,
`Kid*Service` and `KidAssociations*Service` for kids and their links. Their policies follow (`KidPolicy`,
`KidAssociationsPolicy`), and the endpoints that change a link live in the resource's `*AssociationsController`.

Registering, updating and removing a parent or a teacher is one flow on a different flag: `RoleHolders` reads and
writes the account, with what `RoleFlag` says of each role. `ParentCommandService` and `TeacherCommandService` check
the permission and ask their policy between the two.

A failure the API reports as a problem extends `ConflictException` (409) or `BusinessRuleException` (422), and
`ProblemDetailsControllerAdvice` maps it; the database's own failures are answered by
`DatabaseProblemsControllerAdvice`. What no controller sees, because Spring Security or Tomcat refuses it first, is a
problem too: `ProblemReportValve` writes it.

The OpenAPI description says exactly what a request can be. One that it does not allow is a 400; one that it allows, but
that breaks a rule it can't express (a birthdate in the future) or names something that does not exist, is a 422. When
two requests change the same data at the same time, the database may refuse one of them: Aurora DSQL does so at the
commit. Its use case then runs again, up to three times (`@RetryOnConflict`, which `LayerRulesTest` asks of every
service), and only then is the answer a 409 (`concurrent-modification`), which may simply be tried again. A stale
version is answered so at once. A use case can thus run more than once: it does nothing outside the database.

What keeps the description and the application equal:

- `ReadableText` and `MailAddress`, on every text of a request record and of its command.
- `StrictJsonConfiguration`: a value has the type it is declared with, and is never `null` (leave the field out).
- `ListParameters`: a list is sorted by the fields that its elements show, so a `*Model` names them as the entity does
  (`SortFieldRulesTest`). One `sort` value has no more fields than that: its pattern would overflow the stack on a
  longer one.

A list is always in a total order, so no page repeats or skips an element: the one that `sort` asks for, or else the
usual one of its entity (`ORDER`), and then the id. A service queries its page through it
(`ORDER.page(pageable, query)`), so the query has no order of its own (`JpaRepositoryRulesTest`).

A request takes only the query parameters of its operation, each one once: only a list has any (`page`, `size` and
`sort`), and `sort` names each field once at most, with one direction for all of them. Anything else is a `400`
(`QueryParametersInterceptor`, where a new parameter has to be added). The links to the other pages carry that order
without the id, which only the query adds: with a direction of its own, the id would need a second `sort`.

Aurora DSQL compares text byte by byte, where "Zoe" comes before "ana". A text is therefore sorted by its `SortKey`
(lower case, without accents, "ñ" after "n"), which the entity writes to a column of its own. A new text that a list
sorts by needs that column and `withSortKeys` (`SortFieldRulesTest`).

The database is asked in JPQL, the language of JPA, or by the name of a repository's method. `JpqlRulesTest` fails for
SQL, and for what only Hibernate's own language (HQL) allows, such as a `limit` or a `select` without a `from`. Two
things stay in SQL: the migrations, since JPA has no language to change a schema, and the tests that need PostgreSQL
without the application (its plans, roles and logs, rows for a migration to find).

## Between modules

Modules talk through plain Java interfaces, in the same transaction:

- **Questions**: `AdultDirectory` and `ClassroomDirectory`. Their `lockIf*` methods answer and keep the answer true
  until the transaction ends.
- **Vetoes**: before a role or a classroom is removed, every `RoleRevocationGuard` or `ClassroomDeletionGuard` is asked
  whether something still depends on it. A module that comes to depend on one of them adds its own guard.

References across modules are ids, with no JPA association or foreign key. What a foreign key would have prevented is
prevented by locking: creating a link takes a shared lock on the row it points to, and removing that row (or that role)
takes a write lock before asking its guards. On PostgreSQL one waits for the other; DSQL refuses the one that lost, and
it runs again. `ConcurrencyIT` checks this against PostgreSQL.

Splitting a module out means implementing its interfaces with a client, and finding another mechanism than row locks
for the references that then cross services.

A module renders only its own resources: where a response points at another module's resource it carries a link
(`parent` and `classroom` on a kid, `tutor` on a classroom, `director` on a school).
