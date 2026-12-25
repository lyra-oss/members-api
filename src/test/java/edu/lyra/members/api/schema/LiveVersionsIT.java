package edu.lyra.members.api.schema;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.stream.Stream;

import edu.lyra.members.api.environment.DatabaseMigrator;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.exception.FlywayValidateException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Two versions of the application run on one database, and a fix of the older one brings a migration that is newer than
 * those of the version after it. Each version is migrated as a release does it and starts with the application's own
 * settings, on a database that has migrations it does not know. What it does know has to be there, and unchanged.
 */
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
        assertThatCode(() -> application(url, this.fix).validate()).doesNotThrowAnyException();
        assertThatCode(() -> application(url, this.feature).validate()).doesNotThrowAnyException();
    }

    @Test
    void theNextVersionAddsItsMigrationsToADatabaseThatHasTheFix() {
        final String url = SchemaDatabases.create("live_next");
        release(url, this.fix).migrate();

        release(url, this.feature, this.fix).migrate();

        assertThat(SchemaDatabases.exists(url, "feature")).isTrue();
        assertThatCode(() -> application(url, this.feature, this.fix).validate()).doesNotThrowAnyException();
    }

    @Test
    void aVersionDoesNotStartWithoutOneOfItsMigrations() {
        final String url = SchemaDatabases.create("live_lacking");
        release(url, this.fix).migrate();

        final Flyway next = application(url, this.feature, this.fix);

        assertThatThrownBy(next::validate).isInstanceOf(FlywayValidateException.class)
                                          .hasMessageContaining("not applied to database: 20990101000000");
    }

    @Test
    void aVersionDoesNotStartWhenOneOfItsMigrationsChanged() throws IOException {
        final String url = SchemaDatabases.create("live_changed");
        release(url, this.fix).migrate();

        Files.writeString(this.fix.resolve("V20990201000000__fix.sql"), "create table fix (id bigint);");
        final Flyway changed = application(url, this.fix);

        assertThatThrownBy(changed::validate).isInstanceOf(FlywayValidateException.class)
                                             .hasMessageContaining("checksum mismatch");
    }

    /** What the release of a version runs: the migrations there are, and those in some folders. */
    private static Flyway release(final String url, final Path... folders) {
        return SchemaDatabases.release(url).locations(locations(folders)).load();
    }

    /** What that version checks when it starts. */
    private static Flyway application(final String url, final Path... folders) {
        final Properties settings = new Properties();
        try(InputStream file = Files.newInputStream(Path.of("src/main/resources/application.properties"))) {
            settings.load(file);
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
        return SchemaDatabases.flyway(url)
                              .locations(locations(folders))
                              .ignoreMigrationPatterns(
                                      settings.getProperty("spring.flyway.ignore-migration-patterns").split(","))
                              .load();
    }

    private static String[] locations(final Path... folders) {
        final Stream<String> added = Stream.of(folders).map(folder -> "filesystem:" + folder);
        return Stream.concat(Stream.of(DatabaseMigrator.LOCATION), added).toArray(String[]::new);
    }

}
