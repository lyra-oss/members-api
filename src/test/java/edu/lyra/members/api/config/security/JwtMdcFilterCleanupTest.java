package edu.lyra.members.api.config.security;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtMdcFilterCleanupTest
        extends JwtMdcFilterFixture {

    @Test
    void clearsMdcAfterRequest()
            throws ServletException, IOException {
        //@formatter:off
        final Jwt jwt = Jwt.withTokenValue("token")
                           .header("alg", "RS256")
                           .claim(TokenClaims.ID, "user-123")
                           .claim(TokenClaims.NAME, "John Doe")
                           .claim(TokenClaims.EMAIL, "john@example.com")
                           .build();
        //@formatter:on
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));

        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (_, _) -> {});

        assertNull(MDC.get("user.id"));
        assertNull(MDC.get("user.email"));
        assertNull(MDC.get("user.name"));
    }

    @Test
    void clearsMdcEvenWhenFilterChainThrows() {
        //@formatter:off
        final Jwt jwt = Jwt.withTokenValue("token")
                           .header("alg", "RS256")
                           .claim(TokenClaims.ID, "user-123")
                           .claim(TokenClaims.NAME, "John Doe")
                           .claim(TokenClaims.EMAIL, "john@example.com")
                           .build();
        //@formatter:on
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));

        assertThrows(ServletException.class,
                     () -> filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (_, _) -> {
                         throw new ServletException("test error");
                     }));

        assertNull(MDC.get("user.id"));
        assertNull(MDC.get("user.email"));
        assertNull(MDC.get("user.name"));
    }

}
