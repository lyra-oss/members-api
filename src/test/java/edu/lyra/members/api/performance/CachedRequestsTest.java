package edu.lyra.members.api.performance;

import java.util.Map;
import java.util.UUID;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sends every request of {@code statement-budgets.csv} with the cache on: a read sent again does not ask the database,
 * and whatever a request leaves in the cache can be read back.
 */
@AutoConfigureMockMvc
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import({ TestJwtDecoderConfiguration.class, StatementCountSeed.class })
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring")
class CachedRequestsTest
        extends ValkeyFixture {

    @Autowired private MockMvc              mvc;
    @Value("${server.servlet.context-path}")
    private String contextPath;
    @Autowired private EntityManagerFactory factory;
    @Autowired private StatementCountSeed   seed;

    @ParameterizedTest(name = "{0} {1} {2}")
    @CsvFileSource(resources = ApiRequests.BUDGETS, quoteCharacter = '\'')
    void servesARepeatedReadFromTheCache(final String role, final String method, final String path, final int answer,
                                         final long statements, final String body)
            throws Exception {
        final Map<String, UUID> ids  = this.seed.store();
        final var               call = ApiRequests.of(this.contextPath, role, method, path, body, ids);
        final String first = this.mvc.perform(call).andExpect(status().is(answer))
                                     .andReturn().getResponse().getContentAsString();

        if("GET".equals(method)) {
            final Statistics statistics = this.factory.unwrap(SessionFactory.class).getStatistics();
            statistics.clear();
            final String second = this.mvc.perform(call).andExpect(status().is(answer))
                                          .andReturn().getResponse().getContentAsString();
            assertThat(statistics.getPrepareStatementCount()).isZero();
            assertThat(second).isEqualTo(first);
        }
        CacheContents.assertReadableAndExpiring(address());
    }

}
