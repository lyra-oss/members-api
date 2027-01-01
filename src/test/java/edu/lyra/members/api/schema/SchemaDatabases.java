package edu.lyra.members.api.schema;

import java.sql.DriverManager;
import java.util.stream.Stream;

import edu.lyra.members.api.environment.DatabaseMigrator;
import edu.lyra.members.api.environment.Sql;
import edu.lyra.members.api.environment.TestEnvironmentConfiguration;
import lombok.experimental.UtilityClass;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * One PostgreSQL server, with a database for each schema the migration tests compare.
 */
@UtilityClass
public class SchemaDatabases {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse(
            "postgres:18.1")).withEnv("POSTGRES_INITDB_ARGS", TestEnvironmentConfiguration.LIKE_DSQL);

    static {
        POSTGRES.start();
    }

    static String create(final String name) {
        sql(POSTGRES.getJdbcUrl()).execute("create database " + name);
        return "jdbc:postgresql://%s:%d/%s".formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), name);
    }

    public static String migrated(final String name) {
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

    /** The settings the application connects with. */
    static Stream<String> datasource(final String url) {
        return Stream.of("spring.datasource.url=" + url, "spring.datasource.username=" + POSTGRES.getUsername(),
                         "spring.datasource.password=" + POSTGRES.getPassword());
    }

    /** Logged in as the owner of the tables. */
    public static Sql sql(final String url) {
        return new Sql(() -> DriverManager.getConnection(url, POSTGRES.getUsername(), POSTGRES.getPassword()));
    }

    static boolean exists(final String url, final String table) {
        return "t".equals(sql(url).value("select to_regclass('public." + table + "') is not null"));
    }

    static int count(final String url, final String table) {
        return Integer.parseInt(sql(url).value("select count(*) from " + table));
    }

    public static void register(final DynamicPropertyRegistry registry, final String url) {
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

}
