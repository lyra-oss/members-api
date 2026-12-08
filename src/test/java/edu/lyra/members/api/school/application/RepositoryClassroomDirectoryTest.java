package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RepositoryClassroomDirectoryTest {

    @Mock
    private ClassroomRepository classroomRepository;

    private RepositoryClassroomDirectory directory;

    @BeforeEach
    void setUp() {
        this.directory = new RepositoryClassroomDirectory(this.classroomRepository);
    }

    @Test
    void answersFromTheLockedRowWhetherAClassroomExists() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findForShare(id)).thenReturn(Optional.of(new Classroom()));
        assertTrue(this.directory.lockIfExists(id));
        assertFalse(this.directory.lockIfExists(UUID.randomUUID()));
    }

    @Test
    void findsTheTutorOfAClassroom() {
        final UUID      id        = UUID.randomUUID();
        final UUID      tutorId   = UUID.randomUUID();
        final Classroom classroom = new Classroom();
        classroom.setTutorId(tutorId);
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        assertEquals(Optional.of(tutorId), this.directory.tutorOf(id));
        assertEquals(Optional.empty(), this.directory.tutorOf(UUID.randomUUID()));
    }

    @Test
    void tellsWhetherAClassroomBelongsToASchool() {
        final UUID classroomId = UUID.randomUUID();
        final UUID schoolId    = UUID.randomUUID();
        when(this.classroomRepository.existsByIdAndSchoolId(classroomId, schoolId)).thenReturn(true);
        assertTrue(this.directory.belongsTo(classroomId, schoolId));
        assertFalse(this.directory.belongsTo(classroomId, UUID.randomUUID()));
    }

    @Test
    void tellsWhetherATeacherIsInAClassroom() {
        final UUID classroomId = UUID.randomUUID();
        final UUID teacherId   = UUID.randomUUID();
        when(this.classroomRepository.isTaughtOrTutoredBy(classroomId, teacherId)).thenReturn(true);
        assertTrue(this.directory.isTaughtOrTutoredBy(classroomId, teacherId));
        assertFalse(this.directory.isTaughtOrTutoredBy(classroomId, UUID.randomUUID()));
    }

    @Test
    void tellsWhetherAPersonDirectsTheClassroomsSchool() {
        final UUID classroomId = UUID.randomUUID();
        final UUID personId    = UUID.randomUUID();
        when(this.classroomRepository.isDirectedBy(classroomId, personId)).thenReturn(true);
        assertTrue(this.directory.isDirectedBy(classroomId, personId));
        assertFalse(this.directory.isDirectedBy(classroomId, UUID.randomUUID()));
    }

}
