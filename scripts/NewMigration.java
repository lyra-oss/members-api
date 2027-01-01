/*
 * Writes the next migration from the changes made to the entities.
 *
 *     java scripts/NewMigration.java "<what the migration does>"
 *
 * It migrates a throwaway database with the existing migrations, asks Hibernate which statements would bring it up
 * to the entities (MigrationDraftIT, so it needs Docker), and saves them as
 * src/main/resources/db/migration/V<time>__<what>.sql. The version is the time, in UTC and as yyyyMMddHHmmss: two
 * branches, a fix of a released version among them, then never take the same one.
 *
 * Hibernate adds tables, columns, indexes and constraints and changes column types, and nothing else: it never drops,
 * renames or copies data. Read the file, and add those by hand, keeping every live version of the application working
 * on the new schema (add first, drop once none of them uses it). A new column that is not null needs a default or a
 * step that fills it, or the migration fails on a table with rows: MigrationsKeepDataIT tells.
 */

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
static final Path DRAFT      = Path.of("target/migration-draft.sql");
static final Path LOG        = Path.of("target/new-migration.log");

void main(final String[] args)
        throws Exception {
    final String description = String.join(" ", args).strip();
    if(description.isEmpty()) {
        System.err.println("Usage: java scripts/NewMigration.java \"<what the migration does>\"");
        System.exit(2);
    }
    final String slug = description.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    if(slug.isEmpty()) {
        System.err.println("The description needs letters or digits.");
        System.exit(2);
    }
    Files.createDirectories(LOG.getParent());
    Files.deleteIfExists(DRAFT);

    // The test fails when it finds a draft: that is what it is for in CI, and here it is how the draft is made.
    new ProcessBuilder("./scripts/run-schema-checks.sh", "MigrationDraftIT")
            .redirectErrorStream(true).redirectOutput(LOG.toFile()).start().waitFor();

    if(! Files.exists(DRAFT)) {
        System.err.println("MigrationDraftIT left no draft: it did not run. See " + LOG);
        System.exit(1);
    }
    final String draft = Files.readString(DRAFT).strip().lines().map(String::stripTrailing)
                              .collect(java.util.stream.Collectors.joining("\n"))
                              // Hibernate writes PostgreSQL's, which Aurora DSQL refuses: ${async} is "async" there.
                              .replaceAll("(?i)\\bcreate (unique )?index\\b", "create $1index \\${async} if not exists");
    if(draft.isEmpty()) {
        System.out.println("The migrations already give the schema of the entities: nothing to write.");
        return;
    }
    final String version = LocalDateTime.now(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
    final Path   file    = MIGRATIONS.resolve("V%s__%s.sql".formatted(version, slug));
    Files.writeString(file, draft + "\n");
    System.out.println("Wrote " + file + ". Read it, and add what Hibernate cannot: drops, renames and data changes.");
}
