package edu.lyra.members.api.config.jpa;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Makes the application check the schema instead of changing it: the migrations run as a step of the release, with the
 * account that owns the tables, before the application is deployed. At startup Flyway only checks that the database has
 * every migration the application knows, and that none was changed since. A database that is ahead of the application,
 * as one is during a rolling update or after a rollback, passes (Flyway ignores future migrations by default).
 */
@Configuration(proxyBeanMethods = false)
class SchemaValidationConfiguration {

    @Bean
    FlywayMigrationStrategy validateOnly() {
        return Flyway::validate;
    }

}
