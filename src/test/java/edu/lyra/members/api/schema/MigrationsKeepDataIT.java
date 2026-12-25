package edu.lyra.members.api.schema;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every migration after the first is applied to a database that holds a row in each table, as the databases it will
 * run on do: a migration that only works on empty tables (a {@code not null} column without a default, say) fails
 * here, not in the release. No row may be lost, in any table the migration keeps.
 */
class MigrationsKeepDataIT {

    static Stream<Arguments> migrationsAfterTheFirst() {
        final List<String> versions = MigrationFiles.names().stream().map(MigrationFiles::version).toList();
        return IntStream.range(1, versions.size())
                        .mapToObj(index -> Arguments.of(versions.get(index - 1), versions.get(index)));
    }

    @ParameterizedTest(name = "V{1}")
    @MethodSource("migrationsAfterTheFirst")
    void keepsTheRowsOfTheTablesItKeeps(final String before, final String version) {
        final String       url    = SchemaDatabases.migratedTo("data_v" + version, before);
        final List<String> tables = RowSeeder.seed(url);

        SchemaDatabases.migrateTo(url, version);

        tables.stream().filter(table -> SchemaDatabases.exists(url, table))
              .forEach(table -> assertEquals(1, SchemaDatabases.count(url, table), table));
    }

}
