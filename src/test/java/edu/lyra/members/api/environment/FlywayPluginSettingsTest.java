package edu.lyra.members.api.environment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The release migrates with {@code ./mvnw flyway:migrate}, and the integration tests with {@link DatabaseMigrator}:
 * they must run the same files, the same way, and treat the migrations of other versions the same way, or the tests
 * prove something else than the release does.
 */
class FlywayPluginSettingsTest {

    @Test
    void thePluginMigratesFromTheLocationAndWithTheSettingsTheTestsUse() throws IOException {
        final String pom    = Files.readString(Path.of("pom.xml"));
        final int    start  = pom.indexOf("<artifactId>flyway-maven-plugin</artifactId>");
        final String plugin = pom.substring(start, pom.indexOf("</plugin>", start));

        assertTrue(start > 0, "The pom has no flyway-maven-plugin.");
        assertTrue(plugin.contains("<location>" + DatabaseMigrator.LOCATION + "</location>"), plugin);
        assertTrue(plugin.contains("<outOfOrder>true</outOfOrder>"), plugin);
        // A property, and not a setting of the plugin, which would win over the history check's (AWS migrations).
        assertTrue(pom.contains("<flyway.ignoreMigrationPatterns>*:missing,*:future</flyway.ignoreMigrationPatterns>"),
                   "The release would refuse a database that has migrations of other versions.");
        assertFalse(plugin.contains("<ignoreMigrationPatterns>"), plugin);
        assertTrue(pom.contains("<flyway.executeInTransaction>false</flyway.executeInTransaction>"),
                   "DSQL refuses a migration that changes the schema twice in one transaction.");
        assertTrue(pom.contains("<flyway.placeholders.async></flyway.placeholders.async>"),
                   "PostgreSQL, where the release migrates by default, has no \"create index async\".");
        assertTrue(plugin.contains("<logServerErrorDetail>false</logServerErrorDetail>"),
                   "A migration that fails would log the values that broke a rule, which are personal data.");
    }

}
