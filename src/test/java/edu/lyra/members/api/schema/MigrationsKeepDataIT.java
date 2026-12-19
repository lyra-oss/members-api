package edu.lyra.members.api.schema;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import edu.lyra.members.api.environment.DatabaseMigrator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every migration after the first is applied to a database that holds a row in each table, as the databases it will
 * run on do: a migration that only works on empty tables (a {@code not null} column without a default, say) fails
 * here, not in the release. No row may be lost, in any table the migration keeps.
 */
class MigrationsKeepDataIT {

    private static final Pattern VERSION = Pattern.compile("V(\\d+)__.*\\.sql");

    static Stream<Integer> versionsAfterTheFirst() throws IOException {
        try(Stream<Path> files = Files.list(Path.of(DatabaseMigrator.LOCATION.replace("filesystem:", "")))) {
            return files.map(file -> VERSION.matcher(file.getFileName().toString()))
                        .filter(Matcher::matches).map(matcher -> Integer.parseInt(matcher.group(1)))
                        .filter(version -> version > 1).sorted().toList().stream();
        }
    }

    @ParameterizedTest(name = "V{0}")
    @MethodSource("versionsAfterTheFirst")
    void keepsTheRowsOfTheTablesItKeeps(final int version) {
        final String url    = SchemaDatabases.migratedTo("data_v" + version, String.valueOf(version - 1));
        final List<String> tables = RowSeeder.seed(url);

        SchemaDatabases.migrateTo(url, String.valueOf(version));

        tables.stream().filter(table -> SchemaDatabases.exists(url, table))
              .forEach(table -> assertEquals(1, SchemaDatabases.count(url, table), table));
    }

}
