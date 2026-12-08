package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.school.ClassroomDeletionGuard;
import edu.lyra.members.api.school.domain.Classroom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static java.util.UUID.randomUUID;
import static org.instancio.Instancio.of;
import static org.instancio.Select.field;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class ClassroomPolicyTest {

    @Mock
    private ClassroomDeletionGuard deletionGuard;

    private ClassroomPolicy policy;

    @BeforeEach
    void setUp() {
        this.policy = new ClassroomPolicy(List.of(this.deletionGuard));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void allowsAdminToUpdateAnyClassroom() {
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(aClassroom(aTeacherWithId(randomUUID()))));
    }

    private static Classroom aClassroom(final UUID tutorId) {
        //@formatter:off
        return of(Classroom.class).set(field(Classroom.class, "tutorId"), tutorId)
                                  .ignore(field(Classroom.class, "teacherIds"))
                                  .create();
        //@formatter:on
    }

    private static UUID aTeacherWithId(final UUID id) {
        return id;
    }

    @Test
    void allowsCurrentTutorToUpdateTheClassroom() {
        final UUID tutorId = randomUUID();
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(aClassroom(aTeacherWithId(tutorId))));
    }

    @Test
    void rejectsNonTutorTeacherUpdatingTheClassroom() {
        authenticateAs(randomUUID(), "teacher");
        final Classroom classroom = aClassroom(aTeacherWithId(randomUUID()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(classroom));
    }

    @Test
    void rejectsUpdatingAClassroomWithNoTutorByATeacher() {
        authenticateAs(randomUUID(), "teacher");
        final Classroom classroom = aClassroom(null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(classroom));
    }

    @Test
    void rejectsParentUpdatingAClassroom() {
        authenticateAs(randomUUID(), "parent");
        final Classroom classroom = aClassroom(aTeacherWithId(randomUUID()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(classroom));
    }

    @Test
    void rejectsUnauthenticatedUpdate() {
        SecurityContextHolder.clearContext();
        final Classroom classroom = aClassroom(aTeacherWithId(randomUUID()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(classroom));
    }

    @Test
    void allowsAdminToDeleteAClassroomNothingDependsOn() {
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeDelete(aClassroom(aTeacherWithId(randomUUID()))));
    }

    @Test
    void allowsCurrentTutorToDeleteTheirClassroom() {
        final UUID tutorId = randomUUID();
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeDelete(aClassroom(aTeacherWithId(tutorId))));
    }

    @Test
    void propagatesTheRefusalOfAGuardToAnAdmin() {
        authenticateAs(randomUUID(), "admin");
        final Classroom classroom = aClassroom(aTeacherWithId(randomUUID()));
        doThrow(new IllegalStateException("still referenced")).when(this.deletionGuard).verifyDeletable(classroom.getId());
        assertThrows(IllegalStateException.class, () -> this.policy.authorizeDelete(classroom));
    }

    @Test
    void propagatesTheRefusalOfAGuardToTheTutor() {
        final UUID tutorId = randomUUID();
        authenticateAs(tutorId, "teacher");
        final Classroom classroom = aClassroom(aTeacherWithId(tutorId));
        doThrow(new IllegalStateException("still referenced")).when(this.deletionGuard).verifyDeletable(classroom.getId());
        assertThrows(IllegalStateException.class, () -> this.policy.authorizeDelete(classroom));
    }

    @Test
    void rejectsNonTutorTeacherDeletingTheClassroom() {
        authenticateAs(randomUUID(), "teacher");
        final Classroom classroom = aClassroom(aTeacherWithId(randomUUID()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(classroom));
    }

    @Test
    void rejectsDeletingAClassroomWithNoTutorByATeacher() {
        authenticateAs(randomUUID(), "teacher");
        final Classroom classroom = aClassroom(null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(classroom));
    }

    @Test
    void rejectsParentDeletingAClassroom() {
        authenticateAs(randomUUID(), "parent");
        final Classroom classroom = aClassroom(aTeacherWithId(randomUUID()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(classroom));
    }

    @Test
    void rejectsUnauthenticatedDelete() {
        SecurityContextHolder.clearContext();
        final Classroom classroom = aClassroom(aTeacherWithId(randomUUID()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(classroom));
    }

    @Test
    void allowsTheDirectorOfTheSchoolToManageItsClassrooms() {
        final UUID      directorId = randomUUID();
        final Classroom classroom  = aClassroom(aTeacherWithId(randomUUID()));
        classroom.getSchool().setDirectorId(directorId);
        authenticateAs(directorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(classroom));
        assertDoesNotThrow(() -> this.policy.authorizeDelete(classroom));
    }

}
