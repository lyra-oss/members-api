/*
 * Writes the next migration from the changes made to the entities.
 *
 *     java scripts/NewMigration.java "<what the migration does>"
 *
 * It migrates a throwaway database with the existing migrations, asks Hibernate which statements would bring it up
 * to the entities (MigrationDraftIT, so it needs Docker), and saves them as
 * src/main/resources/db/migration/V<next>__<what>.sql.
 *
 * Hibernate adds tables, columns, indexes and constraints and changes column types, and nothing else: it never drops,
 * renames or copies data. Read the file, and add those by hand, keeping the previous version of the application
 * working on the new schema (add first, drop in a later release). A new column that is not null needs a default or a
 * step that fills it, or the migration fails on a table with rows: MigrationsKeepDataIT tells.
 */

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

static final Path    MIGRATIONS = Path.of("src/main/resources/db/migration");
static final Path    DRAFT      = Path.of("target/migration-draft.sql");
static final Path    LOG        = Path.of("target/new-migration.log");
static final Pattern VERSION    = Pattern.compile("V(\\d+)__.*\\.sql");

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
    new ProcessBuilder("./mvnw", "-B", "-q", "-Dmaven.build.cache.enabled=false", "-Dtest=NONE",
                       "-Dsurefire.failIfNoSpecifiedTests=false", "-Dit.test=MigrationDraftIT", "-Djacoco.skip=true",
                       "-Dmaven.javadoc.skip=true", "-Dcyclonedx.skip=true", "verify")
            .redirectErrorStream(true).redirectOutput(LOG.toFile()).start().waitFor();

    if(! Files.exists(DRAFT)) {
        System.err.println("MigrationDraftIT left no draft: it did not run. See " + LOG);
        System.exit(1);
    }
    final String draft = Files.readString(DRAFT).strip().lines().map(String::stripTrailing)
                              .collect(java.util.stream.Collectors.joining("\n"));
    if(draft.isEmpty()) {
        System.out.println("The migrations already give the schema of the entities: nothing to write.");
        return;
    }
    final Path file = MIGRATIONS.resolve("V%d__%s.sql".formatted(this.next(), slug));
    Files.writeString(file, draft + "\n");
    System.out.println("Wrote " + file + ". Read it, and add what Hibernate cannot: drops, renames and data changes.");
}

int next()
        throws IOException {
    try(Stream<Path> files = Files.list(MIGRATIONS)) {
        final List<Integer> versions = files.map(file -> VERSION.matcher(file.getFileName().toString()))
                                            .filter(Matcher::matches).map(matcher -> Integer.parseInt(matcher.group(1)))
                                            .toList();
        return versions.stream().mapToInt(Integer::intValue).max().orElse(0) + 1;
    }
}
