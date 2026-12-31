package edu.lyra.members.api.config.security;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateApplicationOf;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateWithoutAPerson;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationSchoolTest {

    private final UUID school = UUID.randomUUID();

    @AfterEach
    void forgetTheCaller() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void aPersonReadsEverySchool() {
        authenticateAs(UUID.randomUUID());

        assertFalse(AuthenticatedPrincipal.isApplication());
        assertTrue(AuthenticatedPrincipal.mayRead(this.school));
    }

    @Test
    void anApplicationReadsItsOwnSchoolAlone() {
        authenticateApplicationOf(this.school);

        assertTrue(AuthenticatedPrincipal.isApplication());
        assertEquals(this.school, AuthenticatedPrincipal.schoolOfApplication().orElseThrow());
        assertTrue(AuthenticatedPrincipal.mayRead(this.school));
        assertFalse(AuthenticatedPrincipal.mayRead(UUID.randomUUID()));
    }

    @Test
    void anApplicationWithNoSchoolReadsNone() {
        authenticateWithoutAPerson();

        assertTrue(AuthenticatedPrincipal.schoolOfApplication().isEmpty());
        assertFalse(AuthenticatedPrincipal.mayRead(this.school));
    }

    @Test
    void anApplicationWhoseSchoolIsNoIdReadsNone() {
        authenticateApplicationOf("Lyra");

        assertTrue(AuthenticatedPrincipal.schoolOfApplication().isEmpty());
        assertFalse(AuthenticatedPrincipal.mayRead(this.school));
    }
}
