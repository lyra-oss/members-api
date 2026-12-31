package edu.lyra.members.api.schema;

import java.util.stream.Stream;

import edu.lyra.members.api.environment.DatabaseMigrator;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.jdbc.JdbcTestUtils;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * One PostgreSQL server, with a database for each schema the migration tests compare.
 */
public final class SchemaDatabases {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:18.1"));

    static {
        POSTGRES.start();
    }

    private SchemaDatabases() {
    }

    static String create(final String name) {
        jdbc(POSTGRES.getJdbcUrl()).execute("create database " + name);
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

    /** Logged in as the owner of the tables. Each statement gets a connection of its own. */
    public static JdbcTemplate jdbc(final String url) {
        return new JdbcTemplate(
                new DriverManagerDataSource(url, POSTGRES.getUsername(), POSTGRES.getPassword()));
    }

    static boolean exists(final String url, final String table) {
        return Boolean.TRUE.equals(jdbc(url).queryForObject("select to_regclass(?) is not null", Boolean.class,
                                                            "public." + table));
    }

    static int count(final String url, final String table) {
        return JdbcTestUtils.countRowsInTable(jdbc(url), table);
    }

    public static void register(final DynamicPropertyRegistry registry, final String url) {
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

}
