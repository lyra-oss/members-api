package edu.lyra.members.api.environment;

import java.util.Map;

import lombok.experimental.UtilityClass;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;

/**
 * Applies the migrations the way {@code ./mvnw flyway:migrate} does at release time, on PostgreSQL. The plugin's
 * settings are in the pom, and {@code FlywayPluginSettingsTest} keeps these two in step.
 */
@UtilityClass
public class DatabaseMigrator {

    public static final String LOCATION = "filesystem:src/main/resources/db/migration";

    public static void migrate(final String url, final String username, final String password) {
        migrateTo(url, username, password, "latest");
    }

    public static void migrateTo(final String url, final String username, final String password, final String version) {
        settings(url, username, password).target(version).load().migrate();
    }

    public static FluentConfiguration settings(final String url, final String username, final String password) {
        return Flyway.configure()
                     .dataSource(url, username, password)
                     .locations(LOCATION)
                     .outOfOrder(true)
                     .ignoreMigrationPatterns("*:missing", "*:future")
                     .executeInTransaction(false)
                     .jdbcProperties(Map.of("logServerErrorDetail", "false"))
                     .placeholders(Map.of("async", ""));
    }

}
