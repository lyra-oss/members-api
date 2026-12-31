package edu.lyra.members.api.config.security;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.PermissionRefusals.assertRefusedWithoutAnyOf;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateHolding;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PermissionRequirementTest {

    @AfterEach
    void forgetTheCaller() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void acceptsACallerWhoHoldsEveryPermissionAsked() {
        authenticateHolding(UUID.randomUUID(), Permission.KIDS_READ, Permission.PARENTS_READ);
        assertThatCode(() -> AuthenticatedPrincipal.requirePermission(Permission.PARENTS_READ, Permission.KIDS_READ))
                .doesNotThrowAnyException();
    }

    @Test
    void refusesACallerWhoLacksAnyOfThem() {
        assertRefusedWithoutAnyOf(
                () -> AuthenticatedPrincipal.requirePermission(Permission.PARENTS_READ, Permission.KIDS_READ),
                Permission.PARENTS_READ, Permission.KIDS_READ);
    }

    @Test
    void refusesWhenNobodyIsAuthenticated() {
        assertThrows(AccessDeniedException.class,
                     () -> AuthenticatedPrincipal.requirePermission(Permission.KIDS_READ));
    }

}
