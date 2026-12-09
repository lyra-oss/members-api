package edu.lyra.members.api.school.application;

import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.exceptions.SchoolHasReferencesException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static java.util.UUID.randomUUID;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

class SchoolDeletionPolicyTest
        extends SchoolPolicyFixture {

    @Test
    void allowsAdminToDeleteASchoolWithNoReferences() {
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeDelete(aSchool()));
    }

    @Test
    void rejectsAdminDeletingASchoolThatStillHasClassrooms() {
        authenticateAs(randomUUID(), "admin");
        final School school = aSchool();
        when(this.classroomRepository.countBySchoolId(school.getId())).thenReturn(1L);
        assertThrows(SchoolHasReferencesException.class, () -> this.policy.authorizeDelete(school));
    }

    @Test
    void rejectsAdminDeletingASchoolThatStillHasTeachers() {
        authenticateAs(randomUUID(), "admin");
        final School school = aSchool();
        when(this.staffMemberRepository.countBySchoolId(school.getId())).thenReturn(1L);
        assertThrows(SchoolHasReferencesException.class, () -> this.policy.authorizeDelete(school));
    }

    @Test
    void rejectsParentDeletingASchool() {
        authenticateAs(randomUUID(), "parent");
        final School school = aSchool();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(school));
    }

    @Test
    void rejectsTeacherDeletingASchool() {
        authenticateAs(randomUUID(), "teacher");
        final School school = aSchool();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(school));
    }

    @Test
    void rejectsUnauthenticatedDelete() {
        SecurityContextHolder.clearContext();
        final School school = aSchool();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(school));
    }

}
