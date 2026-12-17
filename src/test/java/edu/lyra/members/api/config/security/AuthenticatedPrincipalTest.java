package edu.lyra.members.api.config.security;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticatedPrincipalTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void isAdminReturnsFalseWhenUnauthenticated() {
        assertFalse(AuthenticatedPrincipal.isAdmin());
    }

    private static void authenticateWithAuthorities(final String... authorities) {
        final List<SimpleGrantedAuthority> granted =
                Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("user", "n/a", granted));
    }

    @Test
    void isAdminReturnsTrueForAnAdmin() {
        authenticateWithAuthorities("ROLE_admin");
        assertTrue(AuthenticatedPrincipal.isAdmin());
    }

    @Test
    void isAdminReturnsFalseForANonAdmin() {
        authenticateWithAuthorities("ROLE_parent");
        assertFalse(AuthenticatedPrincipal.isAdmin());
    }

    @Test
    void isSelfReturnsTrueWhenTheIdMatches() {
        final UUID id = UUID.randomUUID();
        authenticateAsJwt(id);
        assertTrue(AuthenticatedPrincipal.isSelf(id));
    }

    private static void authenticateAsJwt(final UUID subject, final String... authorities) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim(TokenClaims.ID, subject.toString())
                            .build();
        final List<SimpleGrantedAuthority> granted =
                Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, granted));
    }

    @Test
    void isSelfReturnsFalseWhenThereIsNoId() {
        authenticateAsJwt(UUID.randomUUID());
        assertFalse(AuthenticatedPrincipal.isSelf(null));
    }

    @Test
    void isSelfReturnsFalseWhenIdDoesNotMatch() {
        authenticateAsJwt(UUID.randomUUID());
        assertFalse(AuthenticatedPrincipal.isSelf(UUID.randomUUID()));
    }

    @Test
    void requireCurrentIdReturnsTheIdClaim() {
        final UUID id = UUID.randomUUID();
        authenticateAsJwt(id);
        assertEquals(id, AuthenticatedPrincipal.requireCurrentId());
    }

    @Test
    void requireCurrentIdThrowsWhenThereIsNoJwtAuthentication() {
        assertThrows(AccessDeniedException.class, AuthenticatedPrincipal::requireCurrentId);
    }

    @Test
    void currentIdReturnsEmptyWhenTheIdClaimIsNotAValidUuid() {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim(TokenClaims.ID, "not-a-uuid").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        assertTrue(AuthenticatedPrincipal.currentId().isEmpty());
    }

    @Test
    void currentIdReturnsEmptyWhenNotAuthenticatedWithAJwt() {
        authenticateWithAuthorities();
        assertTrue(AuthenticatedPrincipal.currentId().isEmpty());
    }

}
