package edu.lyra.members.api.schema;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A database that Hibernate built from the entities before the migrations existed is adopted by the first migration
 * run: it keeps its data, and ends up with the schema the migrations build. The two files are the DDL Hibernate
 * generated for the entities as they were then, from {@code create} and from {@code update}, which name the unique
 * keys differently, and both name the foreign keys with a hash.
 */
class LegacyDatabasesIT {

    private static final String ADULT = """
            insert into adults (id, created_by, created_date, optlock, email, name, parent, surname, teacher)
            values (gen_random_uuid(), 'ann', now(), 0, 'ann@example.org', 'Ann', true, 'Smith', false)""";

    @ParameterizedTest
    @ValueSource(strings = {"create", "update"})
    void isAdoptedWithItsDataAndEndsLikeANewOne(final String action) throws IOException {
        final String legacy = SchemaDatabases.create("legacy_" + action);
        SchemaDatabases.jdbc(legacy).execute(Files.readString(Path.of("src/test/resources/schema/hibernate-%s.sql"
                                                                         .formatted(action))));
        SchemaDatabases.jdbc(legacy).execute(ADULT);

        SchemaDatabases.migrate(legacy);

        final String expected = SchemaDatabases.migrated("new_" + action);
        assertEquals("", SchemaDescription.differences(SchemaDescription.of(expected), SchemaDescription.of(legacy)));
        assertEquals(1, SchemaDatabases.count(legacy, "adults"));
    }

}
