package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.school.ClassroomDeletionGuard;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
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
import static org.mockito.Mockito.verifyNoInteractions;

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
    void anAdminOrTheSchoolsDirectorDoesAnythingWithAClassroom() {
        final UUID      directorId = randomUUID();
        final Classroom classroom  = aClassroom(randomUUID());
        classroom.getSchool().setDirectorId(directorId);
        authenticateAs(directorId, "teacher");
        assertAllowed(classroom);
        authenticateAs(randomUUID(), "admin");
        assertAllowed(classroom);
    }

    private static Classroom aClassroom(final UUID tutorId) {
        //@formatter:off
        return of(Classroom.class).set(field(Classroom.class, "tutorId"), tutorId)
                                  .ignore(field(Classroom.class, "teacherIds"))
                                  .create();
        //@formatter:on
    }

    private void assertAllowed(final Classroom classroom) {
        assertDoesNotThrow(() -> this.policy.authorizeCreate(classroom.getSchool()));
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(classroom));
        assertDoesNotThrow(() -> this.policy.authorizeDelete(classroom));
    }

    @Test
    void theTutorUpdatesTheirClassroomButNeitherCreatesNorDeletesIt() {
        final UUID      tutorId   = randomUUID();
        final Classroom classroom = aClassroom(tutorId);
        final School school = classroom.getSchool();
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(classroom));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate(school));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(classroom));
        verifyNoInteractions(this.deletionGuard);
    }

    @Test
    void nobodyElseManagesAClassroom() {
        final UUID      tutorId   = randomUUID();
        final Classroom classroom = aClassroom(tutorId);
        final Classroom untutored = aClassroom(null);
        assertRefused(classroom);
        authenticateAs(randomUUID(), "teacher");
        assertRefused(classroom);
        assertRefused(untutored);
        // The right id without the teacher role is not the tutor.
        authenticateAs(tutorId, "parent");
        assertRefused(classroom);
    }

    private void assertRefused(final Classroom classroom) {
        final School school = classroom.getSchool();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate(school));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(classroom));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(classroom));
    }

    @Test
    void propagatesTheRefusalOfAGuard() {
        authenticateAs(randomUUID(), "admin");
        final Classroom classroom = aClassroom(randomUUID());
        doThrow(new IllegalStateException("still referenced")).when(this.deletionGuard)
                                                              .verifyDeletable(classroom.getId());
        assertThrows(IllegalStateException.class, () -> this.policy.authorizeDelete(classroom));
    }

}
