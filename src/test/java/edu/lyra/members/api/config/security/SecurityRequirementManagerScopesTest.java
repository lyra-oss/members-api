package edu.lyra.members.api.config.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityRequirementManagerScopesTest
        extends SecurityRequirementManagerFixture {

    @Test
    void deniesWhenARequiredScopeIsMissing()
            throws Exception {
        //@formatter:off
        final Authentication authentication =
                new TestingAuthenticationToken("user", "n/a", new SimpleGrantedAuthority("SCOPE_other.scope"));
        //@formatter:on
        assertFalse(this.decide(() -> authentication, "scopedMethod").isGranted());
    }

    @Test
    void grantsWhenTheRequiredScopeIsPresent()
            throws Exception {
        //@formatter:off
        final Authentication authentication =
                new TestingAuthenticationToken("user", "n/a", new SimpleGrantedAuthority("SCOPE_kids.read"));
        //@formatter:on
        assertTrue(this.decide(() -> authentication, "scopedMethod").isGranted());
    }

    @Test
    void deniesWhenOnlySomeOfSeveralRequiredScopesArePresent()
            throws Exception {
        //@formatter:off
        final Authentication authentication =
                new TestingAuthenticationToken("user", "n/a", new SimpleGrantedAuthority("SCOPE_kids.read"));
        //@formatter:on
        assertFalse(this.decide(() -> authentication, "multiScopeMethod").isGranted());
    }

    @Test
    void grantsWhenEveryRequiredScopeIsPresent()
            throws Exception {
        //@formatter:off
        final Authentication authentication = new TestingAuthenticationToken("user", "n/a",
                new SimpleGrantedAuthority("SCOPE_kids.read"), new SimpleGrantedAuthority("SCOPE_classrooms.read"));
        //@formatter:on
        assertTrue(this.decide(() -> authentication, "multiScopeMethod").isGranted());
    }

    @Test
    void deniesWhenTheScopeIsPresentButNoRequiredRoleIs()
            throws Exception {
        //@formatter:off
        final Authentication authentication =
                new TestingAuthenticationToken("user", "n/a", new SimpleGrantedAuthority("SCOPE_parents.create"));
        //@formatter:on
        assertFalse(this.decide(() -> authentication, "scopedAndRoledMethod").isGranted());
    }

    @Test
    void grantsWhenBothTheScopeAndTheRoleArePresent()
            throws Exception {
        //@formatter:off
        final Authentication authentication = new TestingAuthenticationToken("user", "n/a",
                new SimpleGrantedAuthority("SCOPE_parents.create"), new SimpleGrantedAuthority("ROLE_admin"));
        //@formatter:on
        assertTrue(this.decide(() -> authentication, "scopedAndRoledMethod").isGranted());
    }

}
