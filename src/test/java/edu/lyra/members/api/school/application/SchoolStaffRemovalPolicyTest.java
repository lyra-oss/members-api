package edu.lyra.members.api.school.application;

import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static java.util.UUID.randomUUID;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

class SchoolStaffRemovalPolicyTest
        extends SchoolPolicyFixture {

    @Test
    void allowsATeacherToLeaveTheirSchool() {
        final UUID teacherId = randomUUID();
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeStaffRemoval(aStaffMemberAt(randomUUID(), teacherId)));
    }

    @Test
    void allowsAdminToRemoveATeacherFromTheirSchool() {
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeStaffRemoval(aStaffMemberAt(randomUUID(), randomUUID())));
    }

    @Test
    void rejectsATeacherRemovingAnotherTeacher() {
        authenticateAs(randomUUID(), "teacher");
        final StaffMember member = aStaffMemberAt(randomUUID(), randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeStaffRemoval(member));
    }

    @Test
    void rejectsRemovingATeacherWhoStillHasAClassroom() {
        authenticateAs(randomUUID(), "admin");
        final UUID teacherId = randomUUID();
        when(this.classroomRepository.findIdsTaughtOrTutoredBy(teacherId)).thenReturn(Set.of(randomUUID()));
        final StaffMember member = aStaffMemberAt(randomUUID(), teacherId);
        assertThrows(TeacherAssignedToClassroomException.class, () -> this.policy.authorizeStaffRemoval(member));
    }

}
