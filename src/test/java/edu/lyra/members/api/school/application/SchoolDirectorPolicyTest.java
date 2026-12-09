package edu.lyra.members.api.school.application;

import java.util.UUID;

import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.exceptions.TeacherIsDirectorException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static java.util.UUID.randomUUID;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SchoolDirectorPolicyTest
        extends SchoolPolicyFixture {

    @Test
    void aDirectorTakesInATeacherWithoutASchoolButNotOneFromElsewhere() {
        final UUID   directorId = randomUUID();
        final School school     = aSchoolDirectedBy(directorId);
        final UUID   teacherId  = randomUUID();
        authenticateAs(directorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeStaffAssignment(school, teacherId, null));
        final StaffMember elsewhere = aStaffMemberAt(randomUUID(), teacherId);
        assertThrows(AccessDeniedException.class,
                     () -> this.policy.authorizeStaffAssignment(school, teacherId, elsewhere));
    }

    @Test
    void aDirectorRemovesTeachersFromTheirOwnSchoolOnly() {
        final UUID directorId = randomUUID();
        authenticateAs(directorId, "teacher");
        final StaffMember own = StaffMember.builder().id(randomUUID()).school(aSchoolDirectedBy(directorId)).build();
        assertDoesNotThrow(() -> this.policy.authorizeStaffRemoval(own));
        final StaffMember other = aStaffMemberAt(randomUUID(), randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeStaffRemoval(other));
    }

    @Test
    void theDirectorDoesNotLeaveTheStaffWhileAppointed() {
        final UUID        directorId = randomUUID();
        final StaffMember director   =
                StaffMember.builder().id(directorId).school(aSchoolDirectedBy(directorId)).build();
        final School      elsewhere  = aSchoolWithId(randomUUID());
        authenticateAs(randomUUID(), "admin");
        assertThrows(TeacherIsDirectorException.class, () -> this.policy.authorizeStaffRemoval(director));
        assertThrows(TeacherIsDirectorException.class,
                     () -> this.policy.authorizeStaffAssignment(elsewhere, directorId, director));
    }

    @Test
    void onlyAnAdminChangesTheDirector() {
        final UUID   directorId = randomUUID();
        final School school     = aSchoolDirectedBy(directorId);
        authenticateAs(directorId, "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDirectorChange(school));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeDirectorChange(school));
    }

}
