package edu.lyra.members.api.schema;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The version of a migration is the time it was written, in UTC, so that two branches never take the same one: a fix of
 * a released version and the work on the next one each add theirs without knowing about the other.
 */
class MigrationNamesTest {

    /** Written before that rule. A migration that reached main keeps its name. */
    private static final List<String> NUMBERED = List.of("1", "2", "3");

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("uuuuMMddHHmmss")
                                                                   .withResolverStyle(ResolverStyle.STRICT);

    @Test
    void theNumberedOnesAreStillThere() {
        assertThat(MigrationFiles.names()).extracting(MigrationFiles::version).startsWith("1", "2", "3");
    }

    @Test
    void everyOtherMigrationIsNamedForTheTimeItWasWritten() {
        assertThat(MigrationFiles.names()).isNotEmpty().allSatisfy(name -> {
            if(! NUMBERED.contains(MigrationFiles.version(name))) {
                assertNamedForATime(name);
            }
        });
    }

    @Test
    void acceptsATime() {
        assertThatCode(() -> assertNamedForATime("V20270228235959__add_a_column.sql")).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"V4__the_next_number.sql", "V202701101200__no_seconds.sql",
            "V20271301000000__no_such_month.sql", "V20270229000000__no_such_day.sql"})
    void refusesAnythingElse(final String name) {
        assertThatThrownBy(() -> assertNamedForATime(name)).isInstanceOf(AssertionError.class);
    }

    private static void assertNamedForATime(final String name) {
        assertThat(name).matches("V\\d{14}__[a-z0-9_]+\\.sql");
        assertThatCode(() -> LocalDateTime.parse(MigrationFiles.version(name), TIME))
                .as("Name %s with java scripts/NewMigration.java", name).doesNotThrowAnyException();
    }

}
