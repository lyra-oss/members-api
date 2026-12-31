package edu.lyra.members.api.performance;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.testcontainers.DockerClientFactory;

import edu.lyra.members.api.schema.SchemaDatabases;

import static org.assertj.core.api.Assertions.assertThat;

/** What {@link QueryPlans} finds, asked of a real PostgreSQL with the migrated schema. */
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring") // Needs a container, so it is no judge of mutants.
class QueryPlansTest {

    private static QueryPlans plans;

    static boolean dockerIsHereOrThisIsCi() {
        return System.getenv("CI") != null || DockerClientFactory.instance().isDockerAvailable();
    }

    @BeforeAll
    static void migrate() {
        plans = new QueryPlans(SchemaDatabases.jdbc(SchemaDatabases.migrated("plans") + "?preferQueryMode=simple"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // No index has the column.
            "select * from kids where surname = ?",
            // The only index that has it starts with another.
            "select * from kids where birthdate = ?",
            // An "or" across two tables, which their indexes cannot serve.
            "select count(*) from classrooms c left join classroom_teachers t on t.classroom_id = c.id "
            + "where c.tutor_id = ? or t.teacher_id = ?",
    })
    void findsAStatementThatReadsEverything(final String sql) {
        assertThat(plans.readsThatNeedAnIndex(sql)).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "select * from kids",
            "select count(*) from kids",
            "select * from kids where classroom_id = ?",
            "select * from kids where parent_id = ? and surname = ?",
            "select * from adults where teacher = true order by name, surname, id fetch first ? rows only",
            "update kids set surname = ? where id = ? and optlock = ?",
    })
    void acceptsAStatementThatAnIndexServesOrThatWantsEverything(final String sql) {
        assertThat(plans.readsThatNeedAnIndex(sql)).isEmpty();
    }

}
