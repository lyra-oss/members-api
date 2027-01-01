package edu.lyra.members.api.school.application;

import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static java.util.UUID.randomUUID;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SchoolAssignmentPolicyTest
        extends SchoolPolicyFixture {

    @Test
    void allowsATeacherWithoutASchoolToAssignThemself() {
        final UUID teacherId = randomUUID();
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeStaffAssignment(aSchoolWithId(randomUUID()), teacherId, null));
    }

    @Test
    void allowsATeacherToRepeatTheirOwnAssignment() {
        final UUID teacherId = randomUUID();
        final UUID schoolId  = randomUUID();
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(
                () -> this.policy.authorizeStaffAssignment(aSchoolWithId(schoolId), teacherId,
                                                                  aStaffMemberAt(schoolId, teacherId)));
        verify(this.classroomRepository, never()).findIdsTaughtOrTutoredBy(teacherId);
    }

    @Test
    void rejectsATeacherMovingThemselfToAnotherSchool() {
        final UUID teacherId = randomUUID();
        authenticateAs(teacherId, "teacher");
        final UUID        schoolId = randomUUID();
        final StaffMember current  = aStaffMemberAt(randomUUID(), teacherId);
        final School school = aSchoolWithId(schoolId);
        assertThrows(AccessDeniedException.class,
                     () -> this.policy.authorizeStaffAssignment(school, teacherId, current));
    }

    @Test
    void rejectsATeacherAssigningAnotherTeacher() {
        authenticateAs(randomUUID(), "teacher");
        final UUID schoolId  = randomUUID();
        final UUID teacherId = randomUUID();
        final School school = aSchoolWithId(schoolId);
        assertThrows(AccessDeniedException.class,
                     () -> this.policy.authorizeStaffAssignment(school, teacherId, null));
    }

    @Test
    void allowsAdminToMoveATeacherWithoutClassrooms() {
        authenticateAs(randomUUID(), "admin");
        final UUID teacherId = randomUUID();
        assertDoesNotThrow(() -> this.policy.authorizeStaffAssignment(aSchoolWithId(randomUUID()), teacherId,
                                                                      aStaffMemberAt(randomUUID(), teacherId)));
    }

    @Test
    void rejectsMovingATeacherWhoStillHasAClassroom() {
        authenticateAs(randomUUID(), "admin");
        final UUID teacherId = randomUUID();
        when(this.classroomRepository.findIdsTaughtOrTutoredBy(teacherId)).thenReturn(Set.of(randomUUID()));
        final UUID        schoolId = randomUUID();
        final StaffMember current  = aStaffMemberAt(randomUUID(), teacherId);
        final School school = aSchoolWithId(schoolId);
        assertThrows(TeacherAssignedToClassroomException.class,
                     () -> this.policy.authorizeStaffAssignment(school, teacherId, current));
    }

}
