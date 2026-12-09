package edu.lyra.members.api.school.application;

import edu.lyra.members.api.school.domain.School;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static java.util.UUID.randomUUID;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SchoolPolicyTest
        extends SchoolPolicyFixture {

    @Test
    void onlyAnAdminCreatesASchool() {
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate());
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate());
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeCreate());
    }

    @Test
    void allowsAdminToUpdateASchool() {
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(aSchool()));
    }

    @Test
    void rejectsParentUpdatingASchool() {
        authenticateAs(randomUUID(), "parent");
        final School school = aSchool();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(school));
    }

    @Test
    void rejectsTeacherUpdatingASchool() {
        authenticateAs(randomUUID(), "teacher");
        final School school = aSchool();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(school));
    }

}
