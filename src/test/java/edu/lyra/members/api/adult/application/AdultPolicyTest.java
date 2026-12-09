package edu.lyra.members.api.adult.application;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdultPolicyTest {

    private final AdultPolicy policy = new AdultPolicy();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void onlyAnAdminAdministersAdults() {
        assertThrows(AccessDeniedException.class, this.policy::authorizeAdministration);
        authenticateAs(UUID.randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, this.policy::authorizeAdministration);
        authenticateAs(UUID.randomUUID(), "admin");
        assertDoesNotThrow(this.policy::authorizeAdministration);
    }

}
