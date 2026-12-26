package edu.lyra.members.api.environment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Squawk (scripts/lint-migrations.sh) judges the migrations for the PostgreSQL that they are tested on. */
class SquawkSettingsTest {

    @Test
    void theMigrationsAreCheckedForThePostgresOfTheTests() throws IOException {
        final String version = IntegrationTestEnvironment.POSTGRES_IMAGE.replace("postgres:", "");
        assertThat(Files.readString(Path.of(".squawk.toml"))).contains("pg_version = \"" + version + "\"");
    }

}
