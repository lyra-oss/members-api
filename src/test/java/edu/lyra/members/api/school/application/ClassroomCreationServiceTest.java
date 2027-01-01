package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.exceptions.SchoolMismatchException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ClassroomCreationServiceTest
        extends ClassroomServiceFixture {

    @Test
    void createFailsWithAnUnresolvableReferenceWhenTheSchoolDoesNotExist() {
        final UUID unknownSchool = UUID.randomUUID();
        when(this.schoolRepository.findById(unknownSchool)).thenReturn(Optional.empty());
        final CreateClassroomCommand command = new CreateClassroomCommand(3, "A", unknownSchool, null);
        assertThrows(UnresolvableReferenceException.class, () -> this.commands.create(command));
    }

    @Test
    void createFailsWithAnUnresolvableReferenceWhenTheTutorDoesNotExist() {
        final School school       = aSchool();
        final UUID   unknownTutor = UUID.randomUUID();
        when(this.schoolRepository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.adultDirectory.lockIfTeacher(unknownTutor)).thenReturn(false);
        final CreateClassroomCommand command = new CreateClassroomCommand(3, "A", school.getId(), unknownTutor);
        assertThrows(UnresolvableReferenceException.class, () -> this.commands.create(command));
    }

    @Test
    void createAuthorizesAgainstTheSchoolBeforeLookingAtTheTutor() {
        final School school = aSchool();
        when(this.schoolRepository.findById(school.getId())).thenReturn(Optional.of(school));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeCreate(school);
        final CreateClassroomCommand command =
                new CreateClassroomCommand(3, "A", school.getId(), UUID.randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.commands.create(command));
        verifyNoInteractions(this.adultDirectory);
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void createSucceedsWithoutATutor() {
        final School school = aSchool();
        when(this.schoolRepository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.classroomRepository.save(any(Classroom.class))).thenAnswer(inv -> inv.getArgument(0));
        final ClassroomView view = this.commands.create(new CreateClassroomCommand(3, "A", school.getId(), null));
        assertEquals(3, view.course());
        assertEquals("A", view.group());
    }

    @Test
    void createFailsWhenTheTutorBelongsToADifferentSchool() {
        final School school = aSchool();
        final UUID   tutor  = aTeacherAt(aSchool());
        when(this.schoolRepository.findById(school.getId())).thenReturn(Optional.of(school));
        final CreateClassroomCommand command = new CreateClassroomCommand(3, "A", school.getId(), tutor);
        assertThrows(SchoolMismatchException.class, () -> this.commands.create(command));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void createSavesTheClassroomAtItsSchoolWithItsTutor() {
        final School school = aSchool();
        final UUID   tutor  = aTeacherAt(school);
        when(this.schoolRepository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.classroomRepository.save(any(Classroom.class))).thenAnswer(inv -> inv.getArgument(0));
        final ClassroomView view = this.commands.create(new CreateClassroomCommand(3, "A", school.getId(), tutor));
        assertEquals(3, view.course());
        assertEquals(tutor, view.tutorId());
        final ArgumentCaptor<Classroom> saved = ArgumentCaptor.forClass(Classroom.class);
        verify(this.classroomRepository).save(saved.capture());
        assertEquals(school, saved.getValue().getSchool());
    }

}
