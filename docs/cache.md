# Cache

Hibernate's second-level cache, in [Valkey](https://valkey.io/): what was read is not asked of the database again until
somebody writes it. It is **off** unless configured. On AWS Terraform creates the Valkey, in ElastiCache, and turns it
on (`infra/aws/modules/platform/cache.tf`): there is nothing to set up by hand.

| Property                | Description                                                                             |
|-------------------------|-----------------------------------------------------------------------------------------|
| `members.cache.enabled` | `true` turns it on (`MEMBERS_CACHE_ENABLED`). Default `false`.                           |
| `members.cache.address` | `redis://host:port`, or `rediss://` with TLS (`MEMBERS_CACHE_ADDRESS`)                   |
| `members.cache.user`    | The ElastiCache user to log in as with AWS IAM. Blank, the default: no login            |
| `members.cache.name`    | The replication group, which the login is for. With a user only                         |
| `members.cache.ca`      | A CA, as PEM, for a Valkey whose certificate Java does not trust, such as an emulator's |

With a user, the client signs a token with the credentials of the role it runs as (`IamCacheLogin`), for each connection
it opens: nobody keeps a password.

It is the module that [Redisson](https://redisson.org/) has for Hibernate, set up in `application.properties`. It keeps
every entity (`jakarta.persistence.sharedCache.mode=ALL`), the collections marked `@Cache`, and the results of the
queries marked `@CachedQuery`, the counts of pages included. `CacheRulesTest` fails for a collection or query without
its annotation, and for a paged query without its own `countQuery` (Spring Data counts those without the cache).

What keeps it right:

- A write goes to the database and removes what it changed from the cache. A write to a table also discards every cached
  query of that table.
- A transaction that may write does not read the cache (`WritesReadTheDatabase`), so its permission checks and guards
  see what is stored. Only `@Transactional(readOnly = true)` trusts it.
- Versions that are live together share the entries while their entities and Hibernate are the same (`region_prefix`,
  which `CacheShapeTest` watches). Versions that differ keep their own, and don't remove each other's.
- Every entry expires after 5 minutes. A read can be that old after a migration or a change by hand, a write by a version
  with another prefix, a failover to the second node, a write made while Valkey could not be reached, or with clocks
  that differ (below).
- Without Valkey the database answers. Redisson stops asking for a kind of entry after a failure, and pings until Valkey
  is back. Until then it logs an error when its clean-up of a kind of entry fails.
- Hibernate tells by the time of each which came first, an entry or a write, and takes it from the clock of the instance
  (`ValkeyRegionFactory`), not from Valkey: that would cost a call for every session. While the clocks of two instances
  differ by some time, an entry that one of them read less than that before the other wrote can stay until it expires.
- Only the types listed in `CacheRuntimeHints` are read back from Valkey.

The native image needs two things for Netty, which Redisson talks to Valkey with. Without either, a request that reaches
the cache never gets an answer:

- The experimental option `-H:+SharedArenaSupport` (`META-INF/native-image/edu.lyra/valkey-client`), until Netty
  4.2.23 ([netty#18688](https://github.com/netty/netty/pull/18688)).
- Netty's own settings, not the community ones of the build plugin (`native-maven-plugin` in `pom.xml`).

| Test                    | What it keeps right                                                                  |
|-------------------------|--------------------------------------------------------------------------------------|
| `CachedRequestsTest`    | A read sent again asks the database nothing                                          |
| `CachedWritesTest`      | After each write, every read answers as it does from an empty cache                  |
| `CacheConsistencyTest`  | A write, and a transaction that may write, see what is stored                        |
| `CacheUnavailableTest`  | Requests are answered without a Valkey                                               |
| `CacheOutageTest`       | A Valkey that stops answering does not slow requests down, and is used again         |
| `CachedValueTypesTest`  | What an entity holds can be written to the cache by the native image                 |
| `CachedApplicationIT`   | The image or the JAR, with the cache on: only here does the native image's part show |
| `DeployedCacheIT`       | On the emulated AWS, the function logs in to the cache that Terraform created        |

To try it locally:

```shell
docker run --rm -d -p 6379:6379 valkey/valkey:9.2-alpine
MEMBERS_CACHE_ENABLED=true ./mvnw spring-boot:test-run
```
