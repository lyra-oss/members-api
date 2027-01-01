package edu.lyra.members.api.schema;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The log of the migration step says what Flyway's failure says. It needs what finds the fault, and none of the values
 * of the rows, which are personal data.
 */
class MigrationErrorsIT {

    // Joined in the database, so that the whole of it is in a row and in no statement.
    private static final String MAIL = "concat('ana.gil', '@example.com')";

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            taken   | insert into people select * from people     | 23505 | people_email_key
            missing | insert into people select email from people | 23502 | nick
            """)
    void aMigrationThatFailsNamesWhatBrokeAndNoValue(
            final String database,
            final String statement,
            final String state,
            final String broken,
            @TempDir final Path migrations
    )
            throws IOException {
        Files.writeString(migrations.resolve("V1__fail.sql"), """
                create table people (email text unique, nick text not null);
                insert into people values (%s, 'a');
                %s;
                """.formatted(MAIL, statement));
        final String url    = SchemaDatabases.create("migration_error_" + database);
        final Flyway flyway = SchemaDatabases.release(url).locations("filesystem:" + migrations).load();

        assertThatThrownBy(flyway::migrate)
                .isInstanceOf(FlywayException.class)
                .hasMessageContainingAll(state, broken, "V1__fail.sql", "Line       : 3")
                .satisfies(failure -> assertThat(printed(failure)).doesNotContain("ana.gil@example.com"));
    }

    // With its causes, as a log has it.
    private static String printed(final Throwable failure) {
        final StringWriter text = new StringWriter();
        failure.printStackTrace(new PrintWriter(text));
        return text.toString();
    }

}
