package edu.lyra.members.api.config.security;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;

class JwtMdcFilterTest
        extends JwtMdcFilterFixture {

    private static Jwt.Builder token() {
        return Jwt.withTokenValue("token").header("alg", "RS256");
    }

    private Map<String, String> loggedWith(final Jwt jwt)
            throws ServletException, IOException {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        return this.logged();
    }

    private Map<String, String> logged()
            throws ServletException, IOException {
        final Map<String, String> captured = new HashMap<>();
        final FilterChain chain = (_, _) -> {
            final var context = MDC.getCopyOfContextMap();
            if(context != null) {
                captured.putAll(context);
            }
        };

        this.filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);
        return captured;
    }

    @Test
    void theLogsNameThePersonByTheirIdAndNeverByNameOrMail()
            throws ServletException, IOException {
        final Jwt jwt = token().claim(TokenClaims.ID, "user-123").claim("https://lyra.edu/name", "John Doe")
                               .claim("https://lyra.edu/email", "john@example.com").build();

        assertThat(this.loggedWith(jwt)).containsExactly(Map.entry("user.id", "user-123"));
    }

    @Test
    void aTokenWithoutTheIdNamesNobody()
            throws ServletException, IOException {
        final Jwt jwt = token().claim("https://lyra.edu/email", "john@example.com").build();

        assertThat(this.loggedWith(jwt)).isEmpty();
    }

    @Test
    void aRequestWithoutATokenNamesNobody()
            throws ServletException, IOException {
        assertThat(this.logged()).isEmpty();
    }

}
