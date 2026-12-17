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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JwtMdcFilterTest
        extends JwtMdcFilterFixture {

    @Test
    void populatesMdcWithAllJwtClaims()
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
        final Map<String, String> capturedMdc = new HashMap<>();
        final FilterChain         chain       = (_, _) -> capturedMdc.putAll(MDC.getCopyOfContextMap());

        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);

        assertEquals("user-123", capturedMdc.get("user.id"));
        assertEquals("john@example.com", capturedMdc.get("user.email"));
        assertEquals("John Doe", capturedMdc.get("user.name"));
    }

    @Test
    void populatesMdcWithTheIdOnlyWhenOptionalClaimsAbsent()
            throws ServletException, IOException {
        //@formatter:off
        final Jwt jwt = Jwt.withTokenValue("token")
                           .header("alg", "RS256")
                           .claim(TokenClaims.ID, "user-123")
                           .build();
        //@formatter:on
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        final Map<String, String> capturedMdc = new HashMap<>();
        final FilterChain         chain       = (_, _) -> capturedMdc.putAll(MDC.getCopyOfContextMap());

        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);

        assertEquals("user-123", capturedMdc.get("user.id"));
        assertNull(capturedMdc.get("user.email"));
        assertNull(capturedMdc.get("user.name"));
    }

    @Test
    void doesNotSetUserIdWhenTheIdClaimIsAbsent()
            throws ServletException, IOException {
        //@formatter:off
        final Jwt jwt = Jwt.withTokenValue("token")
                           .header("alg", "RS256")
                           .claim(TokenClaims.EMAIL, "john@example.com")
                           .build();
        //@formatter:on
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        final Map<String, String> capturedMdc = new HashMap<>();
        final FilterChain chain = (_, _) -> {
            final var context = MDC.getCopyOfContextMap();
            if(context != null) {
                capturedMdc.putAll(context);
            }
        };

        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);

        assertNull(capturedMdc.get("user.id"));
        assertEquals("john@example.com", capturedMdc.get("user.email"));
    }

    @Test
    void doesNotPopulateMdcWithoutJwtAuthentication()
            throws ServletException, IOException {
        final Map<String, String> capturedMdc = new HashMap<>();
        final FilterChain chain = (_, _) -> {
            final var context = MDC.getCopyOfContextMap();
            if(context != null) {
                capturedMdc.putAll(context);
            }
        };

        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);

        assertNull(capturedMdc.get("user.id"));
        assertNull(capturedMdc.get("user.email"));
    }

}
