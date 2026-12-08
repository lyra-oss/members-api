package edu.lyra.members.api.person.application;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PersonPolicyTest {

    private final PersonPolicy policy = new PersonPolicy();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void onlyAnAdminAdministersPersons() {
        assertThrows(AccessDeniedException.class, this.policy::authorizeAdministration);
        authenticateAs("parent");
        assertThrows(AccessDeniedException.class, this.policy::authorizeAdministration);
        authenticateAs("admin");
        assertDoesNotThrow(this.policy::authorizeAdministration);
    }

    private static void authenticateAs(final String role) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject(UUID.randomUUID().toString()).build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

}
