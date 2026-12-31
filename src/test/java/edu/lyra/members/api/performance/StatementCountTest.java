package edu.lyra.members.api.performance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.config.security.TokenClaims;
import edu.lyra.members.api.config.web.ApiBasePath;
import jakarta.persistence.EntityManagerFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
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

    private static final String BUDGETS = "/performance/statement-budgets.csv";

    @Autowired private MockMvc              mvc;
    @Autowired private ApiBasePath          apiBasePath;
    @Autowired private EntityManagerFactory factory;
    @Autowired private StatementCountSeed   seed;

    @ParameterizedTest(name = "{0} {1} {2}")
    @CsvFileSource(resources = BUDGETS, quoteCharacter = '\'')
    void sendsTheStatementsOfItsBudget(final String role, final String method, final String path, final int answer,
                                       final long statements, final String body)
            throws Exception {
        final Map<String, UUID> ids = this.seed.store();
        final var call = request(HttpMethod.valueOf(method), this.apiBasePath.contextPath() + resolve(path, ids))
                .contextPath(this.apiBasePath.contextPath()).with(tokenOf(role, ids));
        if(body != null) {
            call.contentType("application/json").content(resolve(body, ids));
        }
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
        try(var file = StatementCountTest.class.getResourceAsStream(BUDGETS)) {
            final Set<String> budgeted = new String(file.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> ! line.startsWith("#")).map(line -> line.split(",\\s*"))
                    .map(columns -> endpoint(columns[1], columns[2])).collect(Collectors.toSet());

            assertThat(endpoints).isNotEmpty().allSatisfy(endpoint -> assertThat(budgeted).contains(endpoint));
        }
    }

    private static String endpoint(final String method, final String path) {
        return method + ' ' + path.replaceFirst("\\?.*", "").replaceAll("\\{\\w+}", "{}");
    }

    private static String resolve(final String template, final Map<String, UUID> ids) {
        String resolved = template;
        for(final Map.Entry<String, UUID> id : ids.entrySet()) {
            resolved = resolved.replace('{' + id.getKey() + '}', id.getValue().toString());
        }
        return resolved;
    }

    /** A token with every permission: of an admin, of the seeded parent or teacher, or of a stranger. */
    private static RequestPostProcessor tokenOf(final String role, final Map<String, UUID> ids) {
        final UUID person = "parent".equals(role) || "teacher".equals(role) ? ids.get(role) : UUID.randomUUID();
        final Stream<String> scopes = Stream.of("schools", "classrooms", "kids", "adults", "parents", "teachers")
                .flatMap(of -> Stream.of("read", "create", "update", "delete").map(to -> "SCOPE_" + of + '.' + to));
        return jwt().jwt(builder -> builder.claim(TokenClaims.ID, person.toString()))
                    .authorities(Stream.concat(scopes, "admin".equals(role) ? Stream.of("ROLE_admin") : Stream.empty())
                                       .map(SimpleGrantedAuthority::new).toArray(SimpleGrantedAuthority[]::new));
    }

}
