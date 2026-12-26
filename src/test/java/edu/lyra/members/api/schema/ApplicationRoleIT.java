package edu.lyra.members.api.schema;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * What the account the application logs in as on AWS can do: use the rows of every table, and nothing else.
 */
class ApplicationRoleIT {

    private static String url;

    @BeforeAll
    static void migrate() {
        url = SchemaDatabases.migrated("application_role");
    }

    @ParameterizedTest
    @ValueSource(strings = {"select * from adults", "delete from kids", "update schools set name = name",
            "insert into schools select * from schools", "select * from flyway_schema_history"})
    void usesTheRows(final String sql) {
        assertThatCode(() -> asTheApplication(sql)).doesNotThrowAnyException();
    }

    @Test
    void usesTheRowsOfATableThatALaterMigrationAdds() {
        SchemaDatabases.jdbc(url).execute("create table later (id int)");

        assertThatCode(() -> asTheApplication("insert into later values (1)")).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"drop table kids", "alter table kids add column extra int", "truncate kids",
            "create table another (id int)", "delete from flyway_schema_history"})
    void changesNeitherTheTablesNorTheirHistory(final String sql) {
        assertThatThrownBy(() -> asTheApplication(sql)).rootCause()
                                                       .hasMessageMatching("(?s).*(must be owner|permission denied).*");
    }

    private static void asTheApplication(final String sql) {
        SchemaDatabases.jdbc(url).execute("set role members_api; " + sql);
    }

}
