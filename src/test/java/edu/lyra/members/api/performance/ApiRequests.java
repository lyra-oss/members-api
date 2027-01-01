package edu.lyra.members.api.performance;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import edu.lyra.members.api.config.security.TestClaims;
import lombok.experimental.UtilityClass;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** The requests of {@code statement-budgets.csv}: a role, a method, a path and a body with the seeded records' ids. */
@UtilityClass
class ApiRequests {

    static final String BUDGETS = "/performance/statement-budgets.csv";

    static MockHttpServletRequestBuilder of(final String contextPath, final String role, final String method,
                                            final String path, final String body, final Map<String, UUID> ids) {
        final var call = request(HttpMethod.valueOf(method), contextPath + resolve(path, ids))
                .contextPath(contextPath).with(tokenOf(role, ids));
        return body == null ? call : call.contentType("application/json").content(resolve(body, ids));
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
        return jwt().jwt(builder -> builder.claim(TestClaims.ID, person.toString()))
                    .authorities(Stream.concat(scopes, "admin".equals(role) ? Stream.of("ROLE_admin") : Stream.empty())
                                       .map(SimpleGrantedAuthority::new).toArray(SimpleGrantedAuthority[]::new));
    }

}
