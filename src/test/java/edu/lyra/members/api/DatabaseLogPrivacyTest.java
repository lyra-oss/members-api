package edu.lyra.members.api;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

/**
 * Runs PostgreSQL with the log settings that {@code database.tf} gives the database on AWS, and reads what it writes: a
 * slow statement and a refused one have to be there, and no value of theirs.
 */
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring") // Needs a container, so it is no judge of mutants.
class DatabaseLogPrivacyTest extends InfrastructureFixture {

    private static final String DATABASE = "infra/aws/modules/platform/database.tf";
    private static final String SECRET   = "a-childs-name";

    static boolean dockerIsHereOrThisIsCi() {
        return System.getenv("CI") != null || DockerClientFactory.instance().isDockerAvailable();
    }

    @Test
    void logsSlowAndRefusedStatementsWithoutTheirValues() throws SQLException {
        assertThat(Integer.parseInt(setting("log_min_duration_statement"))).isBetween(1, 1000);
        final List<String> command = new ArrayList<>(List.of("postgres"));
        Pattern.compile("(log_\\w+)\\s*=\\s*\"(\\w+)\"").matcher(read(DATABASE)).results().forEach(setting -> {
            // Every statement counts as slow here.
            final String value = "log_min_duration_statement".equals(setting.group(1)) ? "0" : setting.group(2);
            command.add("-c");
            command.add(setting.group(1) + '=' + value);
        });

        try(PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.1")) {
            postgres.withCommand(command.toArray(String[]::new)).start();
            try(Connection connection = postgres.createConnection("");
                Statement statement = connection.createStatement()) {
                statement.execute("create table kids (name text unique)");
                insert(connection);
                assertThatThrownBy(() -> insert(connection)).hasMessageContaining("duplicate key");
                statement.execute("select 'the last statement'");
            }
            await().atMost(Duration.ofSeconds(10))
                   .untilAsserted(() -> assertThat(postgres.getLogs()).contains("the last statement"));

            assertThat(postgres.getLogs())
                    .contains("duration:", "insert into kids (name) values ($1)", "ERROR:  duplicate key")
                    .doesNotContain(SECRET);
        }
    }

    private static String setting(final String name) {
        return valueIn(DATABASE, name + "\\s*=\\s*\"(\\w+)\"");
    }

    private static void insert(final Connection connection) throws SQLException {
        try(PreparedStatement insert = connection.prepareStatement("insert into kids (name) values (?)")) {
            insert.setString(1, SECRET);
            insert.executeUpdate();
        }
    }

}
