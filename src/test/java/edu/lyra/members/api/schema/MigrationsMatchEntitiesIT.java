package edu.lyra.members.api.schema;

import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The migrations, applied in order to an empty database, build exactly the schema that Hibernate creates from the
 * entities: no change to the model can reach a release without the migration that makes it.
 */
@DataJpaTest(properties = "spring.jpa.properties.jakarta.persistence.schema-generation.database.action=create")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MigrationsMatchEntitiesIT {

    private static final String ENTITIES   = SchemaDatabases.create("entities");
    private static final String MIGRATIONS = SchemaDatabases.migrated("migrations");

    @DynamicPropertySource
    static void entities(final DynamicPropertyRegistry registry) {
        SchemaDatabases.register(registry, ENTITIES);
    }

    @Test
    void theMigrationsBuildTheSchemaTheEntitiesDescribe() {
        final String differences = SchemaDescription.differences(SchemaDescription.of(ENTITIES),
                                                                 SchemaDescription.of(MIGRATIONS));

        assertEquals("", differences, () -> """
                The migrations (Extra: what only they have) and the entities (Missing: what the migrations lack) differ.
                Run java scripts/NewMigration.java "<what it does>" to write the migration the entities need.
                %s""".formatted(differences));
    }

}
