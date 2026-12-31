package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.exceptions.SchoolMismatchException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassroomTutorServiceTest
        extends ClassroomServiceFixture {

    @Test
    void setTutorReturnsFalseWhenTheClassroomDoesNotExist() {
        final UUID classroomId = UUID.randomUUID();
        final UUID teacher     = aTeacherAt(aSchool());
        when(this.classroomRepository.findById(classroomId)).thenReturn(Optional.empty());
        assertFalse(this.staffCommands.setTutor(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void setTutorReturnsFalseWhenTheTeacherDoesNotExist() {
        final Classroom classroom = aClassroom(aSchool());
        final UUID      teacherId = UUID.randomUUID();
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        when(this.adultDirectory.lockIfTeacher(teacherId)).thenReturn(false);
        assertFalse(this.staffCommands.setTutor(classroom.getId(), teacherId));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void setTutorFailsWhenTheProposedTutorBelongsToADifferentSchool() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(aSchool());
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        final UUID classroomId = classroom.getId();
        assertThrows(SchoolMismatchException.class, () -> this.staffCommands.setTutor(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void setTutorAuthorizesSetsAndSavesWhenValid() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(school);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        assertTrue(this.staffCommands.setTutor(classroom.getId(), teacher));
        verify(this.policy).authorizeUpdate(classroom);
        assertEquals(teacher, classroom.getTutorId());
        verify(this.classroomRepository).save(classroom);
    }

    @Test
    void setTutorAuthorizesAgainstTheOutgoingTutorBeforeOverwritingIt() {
        final School    school        = aSchool();
        final Classroom classroom     = aClassroom(school);
        final UUID      outgoingTutor = aTeacherAt(school);
        final UUID      proposedTutor = aTeacherAt(school);
        classroom.setTutorId(outgoingTutor);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        final AtomicReference<UUID> tutorSeenDuringAuthorization = new AtomicReference<>();
        doAnswer(invocation -> {
            tutorSeenDuringAuthorization.set(((Classroom) invocation.getArgument(0)).getTutorId());
            return null;
        }).when(this.policy).authorizeUpdate(any());
        this.staffCommands.setTutor(classroom.getId(), proposedTutor);
        assertEquals(outgoingTutor, tutorSeenDuringAuthorization.get());
    }

    @Test
    void setTutorPropagatesAnUnauthorizedRejectionWithoutSaving() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(school);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(classroom);
        final UUID classroomId = classroom.getId();
        assertThrows(AccessDeniedException.class, () -> this.staffCommands.setTutor(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
        assertNull(classroom.getTutorId());
    }

    @Test
    void removeTutorIsDoneWhenThereIsNone() {
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        assertTrue(this.staffCommands.removeTutor(classroom.getId()));
        verify(this.policy).authorizeUpdate(classroom);
    }

    @Test
    void removeTutorReturnsFalseWhenThereIsNoClassroom() {
        assertFalse(this.staffCommands.removeTutor(UUID.randomUUID()));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void removeTutorAuthorizesAgainstTheOutgoingTutorBeforeClearingIt() {
        final Classroom classroom = aClassroom(aSchool());
        final UUID      tutorId   = UUID.randomUUID();
        classroom.setTutorId(tutorId);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        final AtomicReference<UUID> tutorSeenDuringAuthorization = new AtomicReference<>();
        doAnswer(invocation -> {
            tutorSeenDuringAuthorization.set(((Classroom) invocation.getArgument(0)).getTutorId());
            return null;
        }).when(this.policy).authorizeUpdate(classroom);
        assertTrue(this.staffCommands.removeTutor(classroom.getId()));
        assertEquals(tutorId, tutorSeenDuringAuthorization.get());
        assertNull(classroom.getTutorId());
        verify(this.classroomRepository).save(classroom);
    }

}
