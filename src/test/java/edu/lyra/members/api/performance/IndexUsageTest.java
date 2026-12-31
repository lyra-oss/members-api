package edu.lyra.members.api.performance;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.DockerClientFactory;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.config.web.ApiBasePath;
import edu.lyra.members.api.schema.SchemaDatabases;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sends the requests of {@code statement-budgets.csv}, which cover every endpoint, to the application on PostgreSQL
 * with the schema of the migrations, and fails for a statement that has to read a whole table to find some rows of it:
 * the sign of a missing index, or of a condition that no index can serve.
 */
@AutoConfigureMockMvc
@SpringBootTest(properties = "spring.jpa.properties.jakarta.persistence.schema-generation.database.action=none")
@Import({ TestJwtDecoderConfiguration.class, StatementCountSeed.class, SentStatements.class })
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring")
class IndexUsageTest {

    @Autowired private MockMvc            mvc;
    @Autowired private ApiBasePath        apiBasePath;
    @Autowired private StatementCountSeed seed;
    @Autowired private SentStatements     sent;

    @Value("${spring.datasource.url}")
    private String url;

    static boolean dockerIsHereOrThisIsCi() {
        return System.getenv("CI") != null || DockerClientFactory.instance().isDockerAvailable();
    }

    @DynamicPropertySource
    static void migratedDatabase(final DynamicPropertyRegistry registry) {
        SchemaDatabases.register(registry, SchemaDatabases.migrated("index_usage"));
    }

    @ParameterizedTest(name = "{0} {1} {2}")
    @CsvFileSource(resources = ApiRequests.BUDGETS, quoteCharacter = '\'')
    void findsItsRowsByAnIndex(final String role, final String method, final String path, final int answer,
                               final long statements, final String body)
            throws Exception {
        final Map<String, UUID> ids  = this.seed.store();
        final var               call = ApiRequests.of(this.apiBasePath.contextPath(), role, method, path, body, ids);
        this.sent.clear();

        this.mvc.perform(call).andExpect(status().is(answer));

        assertThat(this.sent.all().isEmpty()).isEqualTo(statements == 0);
        final QueryPlans plans = new QueryPlans(SchemaDatabases.jdbc(this.url + "?preferQueryMode=simple"));
        assertThat(this.sent.all().stream().filter(sql -> ! plans.readsThatNeedAnIndex(sql).isEmpty()).toList())
                .as("Statements that read everything").isEmpty();
    }

}
