package edu.lyra.members.api.environment;

import org.flywaydb.core.Flyway;

/**
 * Applies the migrations the way {@code ./mvnw flyway:migrate} does at release time: same files, and a database that
 * has tables but no history is baselined at version 1 (what Hibernate built) instead of refused. The plugin's
 * settings are in the pom, and {@code FlywayPluginSettingsTest} keeps these two in step.
 */
public final class DatabaseMigrator {

    public static final String LOCATION = "filesystem:src/main/resources/db/migration";

    private DatabaseMigrator() {
    }

    public static void migrate(final String url, final String username, final String password) {
        migrateTo(url, username, password, "latest");
    }

    public static void migrateTo(final String url, final String username, final String password, final String version) {
        Flyway.configure()
              .dataSource(url, username, password)
              .locations(LOCATION)
              .baselineOnMigrate(true)
              .target(version)
              .load()
              .migrate();
    }

}
