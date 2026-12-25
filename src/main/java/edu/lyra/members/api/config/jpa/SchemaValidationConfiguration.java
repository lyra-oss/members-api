package edu.lyra.members.api.config.jpa;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Makes the application check the schema instead of changing it: the migrations run as a step of the release, with the
 * account that owns the tables, before the application is deployed. At startup Flyway only checks that the database has
 * every migration the application knows, and that none was changed since. A database with migrations that the
 * application does not know passes, as one has during a rolling update, after a rollback, or once another live version
 * has migrated it ({@code spring.flyway.ignore-migration-patterns}).
 */
@Configuration(proxyBeanMethods = false)
class SchemaValidationConfiguration {

    @Bean
    FlywayMigrationStrategy validateOnly() {
        return Flyway::validate;
    }

}
