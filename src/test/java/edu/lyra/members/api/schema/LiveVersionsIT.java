package edu.lyra.members.api.schema;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import edu.lyra.members.api.config.jpa.StartupSchemaCheck;
import edu.lyra.members.api.environment.DatabaseMigrator;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.exception.FlywayValidateException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Two versions of the application run on one database, and a fix of the older one brings a migration that is newer than
 * those of the version after it. Each version is migrated as a release does it and checks the schema as it does when it
 * starts, on a database that has migrations it does not know. What it does know has to be there, and unchanged.
 */
@Tag("spring")
class LiveVersionsIT {

    @TempDir
    private Path feature;
    @TempDir
    private Path fix;

    @BeforeEach
    void writeTheMigrations() throws IOException {
        Files.writeString(this.feature.resolve("V20990101000000__feature.sql"), "create table feature (id int);");
        Files.writeString(this.fix.resolve("V20990201000000__fix.sql"), "create table fix (id int);");
    }

    @Test
    void aFixOfTheOlderVersionMigratesADatabaseTheNewerOneMigratedBefore() {
        final String url = SchemaDatabases.create("live_fix");
        release(url, this.feature).migrate();

        release(url, this.fix).migrate();

        assertThat(SchemaDatabases.exists(url, "fix")).isTrue();
        assertThat(start(url, this.fix)).isEmpty();
        assertThat(start(url, this.feature)).isEmpty();
    }

    @Test
    void theNextVersionAddsItsMigrationsToADatabaseThatHasTheFix() {
        final String url = SchemaDatabases.create("live_next");
        release(url, this.fix).migrate();

        release(url, this.feature, this.fix).migrate();

        assertThat(SchemaDatabases.exists(url, "feature")).isTrue();
        assertThat(start(url, this.feature, this.fix)).isEmpty();
    }

    @Test
    void aVersionDoesNotStartWithoutOneOfItsMigrations() {
        final String url = SchemaDatabases.create("live_lacking");
        release(url, this.fix).migrate();

        assertThat(start(url, this.feature, this.fix)).hasValueSatisfying(failure -> assertThat(failure)
                .rootCause().isInstanceOf(FlywayValidateException.class)
                .hasMessageContaining("not applied to database: 20990101000000"));
    }

    @Test
    void aVersionDoesNotStartWhenOneOfItsMigrationsChanged() throws IOException {
        final String url = SchemaDatabases.create("live_changed");
        release(url, this.fix).migrate();

        Files.writeString(this.fix.resolve("V20990201000000__fix.sql"), "create table fix (id bigint);");

        assertThat(start(url, this.fix)).hasValueSatisfying(failure -> assertThat(failure)
                .rootCause().isInstanceOf(FlywayValidateException.class)
                .hasMessageContaining("checksum mismatch"));
    }

    /** What the release of a version runs: the migrations there are, and those in some folders. */
    private static Flyway release(final String url, final Path... folders) {
        return SchemaDatabases.release(url)
                              .locations(locations(DatabaseMigrator.LOCATION, folders).toArray(String[]::new))
                              .load();
    }

    /** What that version does with the schema when it starts, with the migrations it carries in its jar. */
    private static Optional<Throwable> start(final String url, final Path... folders) {
        final String locations = locations("classpath:db/migration", folders).collect(Collectors.joining(","));
        return StartupSchemaCheck.failure(Stream.concat(SchemaDatabases.datasource(url),
                                                        Stream.of("spring.flyway.locations=" + locations))
                                                .toArray(String[]::new));
    }

    private static Stream<String> locations(final String migrations, final Path... folders) {
        return Stream.concat(Stream.of(migrations), Stream.of(folders).map(folder -> "filesystem:" + folder));
    }

}
