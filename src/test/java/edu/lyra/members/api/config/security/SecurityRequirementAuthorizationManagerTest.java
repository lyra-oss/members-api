package edu.lyra.members.api.config.security;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityRequirementAuthorizationManagerTest
        extends SecurityRequirementManagerFixture {

    @Test
    void deniesWhenThereIsNoAuthentication() {
        assertFalse(this.isGranted(() -> null));
    }

    @Test
    void deniesWhenNotAuthenticated() {
        final TestingAuthenticationToken token = new TestingAuthenticationToken("user", "n/a");
        token.setAuthenticated(false);
        assertFalse(this.isGranted(() -> token));
    }

    @Test
    void deniesAnonymousAuthentication() {
        //@formatter:off
        final Authentication anonymous = new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));
        //@formatter:on
        assertFalse(this.isGranted(() -> anonymous));
    }

    @Test
    void grantsAGenuinelyAuthenticatedCallerWhenNoScopeOrRoleIsRequired()
            throws Exception {
        assertTrue(this.decide(this::authenticatedWithNoAuthorities, "openMethod").isGranted());
    }

    @Test
    void grantsWhenAnyOneOfSeveralAcceptedRolesIsPresent()
            throws Exception {
        final Authentication authentication =
                new TestingAuthenticationToken("user", "n/a", new SimpleGrantedAuthority("ROLE_teacher"));
        assertTrue(this.decide(() -> authentication, "multiRoleMethod").isGranted());
    }

    @Test
    void deniesWhenNoneOfSeveralAcceptedRolesIsPresent()
            throws Exception {
        final Authentication authentication =
                new TestingAuthenticationToken("user", "n/a", new SimpleGrantedAuthority("ROLE_parent"));
        assertFalse(this.decide(() -> authentication, "multiRoleMethod").isGranted());
    }

}
