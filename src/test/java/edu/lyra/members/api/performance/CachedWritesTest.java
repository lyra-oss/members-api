package edu.lyra.members.api.performance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.config.web.ApiBasePath;
import jakarta.persistence.EntityManagerFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * After each write of {@code statement-budgets.csv}, every read of it answers what it answers with the cache emptied:
 * no write leaves behind an entry, a collection or a query result that it changed.
 */
@AutoConfigureMockMvc
@SpringBootTest
@Import({ TestJwtDecoderConfiguration.class, StatementCountSeed.class })
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring")
class CachedWritesTest
        extends ValkeyFixture {

    @Autowired private MockMvc              mvc;
    @Autowired private ApiBasePath          apiBasePath;
    @Autowired private EntityManagerFactory factory;
    @Autowired private StatementCountSeed   seed;

    @ParameterizedTest(name = "{0} {1} {2}")
    @CsvFileSource(resources = ApiRequests.BUDGETS, quoteCharacter = '\'')
    void leavesNothingStaleBehindAWrite(final String role, final String method, final String path, final int answer,
                                        final long statements, final String body)
            throws Exception {
        if("GET".equals(method)) {
            return;
        }
        final Map<String, UUID> ids   = this.seed.store();
        final List<String[]>    reads = reads();
        this.answersTo(reads, ids);

        this.mvc.perform(ApiRequests.of(this.apiBasePath.contextPath(), role, method, path, body, ids))
                .andExpect(status().is(answer));
        final List<String> afterTheWrite = this.answersTo(reads, ids);
        this.factory.unwrap(SessionFactory.class).getCache().evictAllRegions();

        assertThat(afterTheWrite).containsExactlyElementsOf(this.answersTo(reads, ids));
    }

    /** The reads of the budgets: who asks, and for what. */
    private static List<String[]> reads()
            throws IOException {
        try(var budgets = CachedWritesTest.class.getResourceAsStream(ApiRequests.BUDGETS)) {
            return new String(budgets.readAllBytes(), StandardCharsets.UTF_8)
                    .lines().filter(line -> ! line.isBlank() && ! line.startsWith("#"))
                    .map(line -> Arrays.stream(line.split(",")).map(String::strip).toArray(String[]::new))
                    .filter(columns -> "GET".equals(columns[1]))
                    .toList();
        }
    }

    private List<String> answersTo(final List<String[]> reads, final Map<String, UUID> ids)
            throws Exception {
        assertThat(reads).isNotEmpty();
        final List<String> answers = new ArrayList<>();
        for(final String[] read : reads) {
            final var response = this.mvc.perform(ApiRequests.of(this.apiBasePath.contextPath(), read[0], "GET",
                                                                 read[2], null, ids))
                                         .andReturn().getResponse();
            answers.add(read[0] + ' ' + read[2] + " -> " + response.getStatus() + ' ' + response.getContentAsString());
        }
        return answers;
    }

}
