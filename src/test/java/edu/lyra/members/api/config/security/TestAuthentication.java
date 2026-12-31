package edu.lyra.members.api.config.security;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.springframework.security.core.GrantedAuthority;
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

    /** A caller who holds every permission, so that a test is about what comes after the permission check. */
    public static void authenticateAs(final UUID subject, final String... roles) {
        authenticate(subject, Stream.concat(
                Stream.of(roles).map(role -> "ROLE_" + role),
                Arrays.stream(Permission.values()).map(Permission::authority)).toList());
    }

    /** A caller who holds these permissions and no other. */
    public static void authenticateHolding(final UUID subject, final Permission... permissions) {
        authenticate(subject, Arrays.stream(permissions).map(Permission::authority).toList());
    }

    /** A token that holds these permissions and no person's id, as an application's own would. */
    public static void authenticateWithoutAPerson(final Permission... permissions) {
        authenticate(Jwt.withTokenValue("token").header("alg", "none").subject("consumer@clients").build(),
                     Arrays.stream(permissions).map(Permission::authority).toList());
    }

    /** An application whose token names this school, which may be no id at all. */
    public static void authenticateApplicationOf(final Object school, final Permission... permissions) {
        authenticate(Jwt.withTokenValue("token").header("alg", "none").claim(TokenClaims.SCHOOL, school.toString())
                        .build(), Arrays.stream(permissions).map(Permission::authority).toList());
    }

    private static void authenticate(final UUID subject, final List<String> authorities) {
        authenticate(Jwt.withTokenValue("token").header("alg", "none").claim(TokenClaims.ID, subject.toString())
                        .build(), authorities);
    }

    private static void authenticate(final Jwt jwt, final List<String> authorities) {
        final List<GrantedAuthority> granted = authorities.stream()
                .<GrantedAuthority>map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, granted));
    }

}
