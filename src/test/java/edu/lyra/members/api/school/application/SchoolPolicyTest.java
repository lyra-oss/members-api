package edu.lyra.members.api.school.application;

import java.util.UUID;

import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import edu.lyra.members.api.school.exceptions.SchoolHasReferencesException;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToClassroomException;
import edu.lyra.members.api.school.exceptions.TeacherIsDirectorException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static java.util.UUID.randomUUID;
import static org.instancio.Instancio.of;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchoolPolicyTest {

    @Mock
    private ClassroomRepository classroomRepository;
    @Mock
    private StaffMemberRepository staffMemberRepository;

    private SchoolPolicy policy;

    @BeforeEach
    void setUp() {
        this.policy = new SchoolPolicy(this.classroomRepository, this.staffMemberRepository);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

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

    private static School aSchool() {
        return of(School.class).create();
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
        verify(this.classroomRepository, never()).existsByTutorIdOrTeacherIds(teacherId);
    }

    private static StaffMember aStaffMemberAt(final UUID schoolId, final UUID teacherId) {
        return StaffMember.builder().id(teacherId).school(aSchoolWithId(schoolId)).build();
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
        when(this.classroomRepository.existsByTutorIdOrTeacherIds(teacherId)).thenReturn(true);
        final UUID        schoolId = randomUUID();
        final StaffMember current  = aStaffMemberAt(randomUUID(), teacherId);
        final School school = aSchoolWithId(schoolId);
        assertThrows(TeacherAssignedToClassroomException.class,
                     () -> this.policy.authorizeStaffAssignment(school, teacherId, current));
    }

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
        when(this.classroomRepository.existsByTutorIdOrTeacherIds(teacherId)).thenReturn(true);
        final StaffMember member = aStaffMemberAt(randomUUID(), teacherId);
        assertThrows(TeacherAssignedToClassroomException.class, () -> this.policy.authorizeStaffRemoval(member));
    }

    private static School aSchoolWithId(final UUID schoolId) {
        final School school = new School();
        ReflectionTestUtils.setField(school, "id", schoolId);
        return school;
    }

    private static School aSchoolDirectedBy(final UUID directorId) {
        final School school = aSchoolWithId(randomUUID());
        school.setDirectorId(directorId);
        return school;
    }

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
