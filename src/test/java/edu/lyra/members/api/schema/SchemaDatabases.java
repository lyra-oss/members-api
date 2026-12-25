package edu.lyra.members.api.schema;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import edu.lyra.members.api.environment.DatabaseMigrator;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * One PostgreSQL server, with a database for each schema the migration tests compare.
 */
final class SchemaDatabases {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:18.1"));

    static {
        POSTGRES.start();
    }

    private SchemaDatabases() {
    }

    static String create(final String name) {
        try(Connection connection = connect(POSTGRES.getJdbcUrl());
            var statement = connection.createStatement()) {
            statement.execute("create database " + name);
        } catch(final SQLException e) {
            throw new IllegalStateException(e);
        }
        return "jdbc:postgresql://%s:%d/%s".formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), name);
    }

    static String migrated(final String name) {
        return migratedTo(name, "latest");
    }

    static String migratedTo(final String name, final String version) {
        final String url = create(name);
        DatabaseMigrator.migrateTo(url, POSTGRES.getUsername(), POSTGRES.getPassword(), version);
        return url;
    }

    static void migrate(final String url) {
        DatabaseMigrator.migrate(url, POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    static void migrateTo(final String url, final String version) {
        DatabaseMigrator.migrateTo(url, POSTGRES.getUsername(), POSTGRES.getPassword(), version);
    }

    /** How a release migrates. */
    static FluentConfiguration release(final String url) {
        return DatabaseMigrator.settings(url, POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    /** A connection and no setting, for what brings its own. */
    static FluentConfiguration flyway(final String url) {
        return Flyway.configure().dataSource(url, POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    static boolean exists(final String url, final String table) {
        try(Connection connection = connect(url);
            var statement = connection.createStatement();
            var rows = statement.executeQuery("select to_regclass('public." + table + "') is not null")) {
            rows.next();
            return rows.getBoolean(1);
        } catch(final SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    static void execute(final String url, final String sql) {
        try(Connection connection = connect(url);
            var statement = connection.createStatement()) {
            statement.execute(sql);
        } catch(final SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    static int count(final String url, final String table) {
        try(Connection connection = connect(url);
            var statement = connection.createStatement();
            var rows = statement.executeQuery("select count(*) from " + table)) {
            rows.next();
            return rows.getInt(1);
        } catch(final SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    static void register(final DynamicPropertyRegistry registry, final String url) {
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    static Connection connect(final String url) throws SQLException {
        return DriverManager.getConnection(url, POSTGRES.getUsername(), POSTGRES.getPassword());
    }

}
