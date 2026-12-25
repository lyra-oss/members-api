package edu.lyra.members.api.schema;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Applies the migrations, then asks Hibernate which statements would bring that database up to the entities. They are
 * written, not run, to {@value #DRAFT}: the draft of the next migration, to review before it is committed. Hibernate
 * adds tables, columns, indexes and constraints and changes column types, but never drops or renames anything: that is
 * left to the author, and {@link MigrationsMatchEntitiesIT} reports it.
 */
@DataJpaTest(properties = {
        "spring.jpa.properties.jakarta.persistence.schema-generation.database.action=none",
        "spring.jpa.properties.jakarta.persistence.schema-generation.scripts.action=update",
        "spring.jpa.properties.jakarta.persistence.schema-generation.scripts.create-target=" + MigrationDraftIT.DRAFT,
        "spring.jpa.properties.hibernate.hbm2ddl.schema-generation.script.append=false",
        "spring.jpa.properties.hibernate.format_sql=true"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MigrationDraftIT {

    static final String DRAFT = "target/migration-draft.sql";

    private static final String MIGRATED = SchemaDatabases.migrated("draft");

    @DynamicPropertySource
    static void migrated(final DynamicPropertyRegistry registry) {
        SchemaDatabases.register(registry, MIGRATED);
    }

    @Test
    void theMigrationsLeaveNothingForHibernateToAdd() throws IOException {
        final Path   file  = Path.of(DRAFT);
        final String draft = Files.exists(file) ? Files.readString(file).strip() : "";
        assertEquals("", draft, () -> """
                The entities need statements that no migration runs. Review %s and save it as a new migration,
                src/main/resources/db/migration/V<yyyyMMddHHmmss, the time in UTC>__<what it does>.sql:
                %s""".formatted(DRAFT, draft));
    }

}
