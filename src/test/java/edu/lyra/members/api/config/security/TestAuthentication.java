package edu.lyra.members.api.config.security;

import java.util.UUID;
import java.util.stream.Stream;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Puts a JWT principal in the security context, for tests that call services and policies directly. Clear the context
 * after each test.
 */
public final class TestAuthentication {

    private TestAuthentication() {}

    public static void authenticateAs(final UUID subject, final String... roles) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim(TokenClaims.ID, subject.toString())
                            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                jwt, Stream.of(roles).map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList()));
    }

}
