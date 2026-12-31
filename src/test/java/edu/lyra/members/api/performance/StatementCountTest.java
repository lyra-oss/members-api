package edu.lyra.members.api.performance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Holds every endpoint to the number of database statements in {@code statement-budgets.csv}, permission checks
 * included, so that a change that sends more (a query for each row of a page, a row read twice) fails the build.
 */
@AutoConfigureMockMvc
@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import({ TestJwtDecoderConfiguration.class, StatementCountSeed.class })
@Tag("spring")
class StatementCountTest {

    @Autowired private MockMvc              mvc;
    @Value("${server.servlet.context-path}")
    private String contextPath;
    @Autowired private EntityManagerFactory factory;
    @Autowired private StatementCountSeed   seed;

    @ParameterizedTest(name = "{0} {1} {2}")
    @CsvFileSource(resources = ApiRequests.BUDGETS, quoteCharacter = '\'')
    void sendsTheStatementsOfItsBudget(final String role, final String method, final String path, final int answer,
                                       final long statements, final String body)
            throws Exception {
        final Map<String, UUID> ids = this.seed.store();
        final var call = ApiRequests.of(this.contextPath, role, method, path, body, ids);
        final Statistics statistics = this.factory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        this.mvc.perform(call).andExpect(status().is(answer));

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(statements);
    }

    /** A new endpoint needs its budget: add its line to the file. */
    @Test
    void everyEndpointHasABudget(
            @Autowired @Qualifier("requestMappingHandlerMapping") final RequestMappingHandlerMapping mapping
    ) throws IOException {
        final Set<String> endpoints = mapping.getHandlerMethods().entrySet().stream()
                .filter(entry -> entry.getValue().getBeanType().getPackageName().startsWith("edu.lyra."))
                .flatMap(entry -> entry.getKey().getMethodsCondition().getMethods().stream()
                        .flatMap(method -> entry.getKey().getPatternValues().stream()
                                                .map(pattern -> endpoint(method.name(), pattern))))
                .collect(Collectors.toCollection(TreeSet::new));
        try(var file = StatementCountTest.class.getResourceAsStream(ApiRequests.BUDGETS)) {
            final Set<String> budgeted = new String(file.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> ! line.startsWith("#")).map(line -> line.split(",\\s*"))
                    .map(columns -> endpoint(columns[1], columns[2])).collect(Collectors.toSet());

            assertThat(endpoints).isNotEmpty().allSatisfy(endpoint -> assertThat(budgeted).contains(endpoint));
        }
    }

    private static String endpoint(final String method, final String path) {
        return method + ' ' + path.replaceFirst("\\?.*", "").replaceAll("\\{\\w+}", "{}");
    }

}
