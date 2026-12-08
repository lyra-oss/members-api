package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepositoryClassroomDirectoryTest {

    @Mock
    private ClassroomRepository classroomRepository;

    private RepositoryClassroomDirectory directory;

    @BeforeEach
    void setUp() {
        this.directory = new RepositoryClassroomDirectory(this.classroomRepository);
    }

    @Test
    void tellsWhetherAClassroomExists() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.existsById(id)).thenReturn(true);
        assertTrue(this.directory.exists(id));
        assertFalse(this.directory.exists(UUID.randomUUID()));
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
    void listsTheClassroomsATeacherIsIn() {
        final UUID      teacherId  = UUID.randomUUID();
        final Set<UUID> classrooms = Set.of(UUID.randomUUID());
        when(this.classroomRepository.findIdsByTutorIdOrTeacherIds(teacherId)).thenReturn(classrooms);
        assertEquals(classrooms, this.directory.classroomsTaughtOrTutoredBy(teacherId));
    }

}
