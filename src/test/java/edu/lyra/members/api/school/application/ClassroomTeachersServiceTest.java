package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.exceptions.SchoolMismatchException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassroomTeachersServiceTest
        extends ClassroomServiceFixture {

    @Test
    void addTeacherReturnsFalseWhenTheClassroomDoesNotExist() {
        final UUID classroomId = UUID.randomUUID();
        final UUID teacher     = aTeacherAt(aSchool());
        when(this.classroomRepository.findById(classroomId)).thenReturn(Optional.empty());
        assertFalse(this.staffCommands.addTeacher(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void addTeacherReturnsFalseWhenTheTeacherDoesNotExist() {
        final Classroom classroom = aClassroom(aSchool());
        final UUID teacherId = UUID.randomUUID();
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        when(this.adultDirectory.lockIfTeacher(teacherId)).thenReturn(false);
        assertFalse(this.staffCommands.addTeacher(classroom.getId(), teacherId));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void addTeacherFailsWhenTheTeacherBelongsToADifferentSchool() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(aSchool());
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        final UUID classroomId = classroom.getId();
        assertThrows(SchoolMismatchException.class, () -> this.staffCommands.addTeacher(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void addTeacherAuthorizesAddsAndSavesWhenValid() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(school);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        assertTrue(this.staffCommands.addTeacher(classroom.getId(), teacher));
        verify(this.policy).authorizeUpdate(classroom);
        assertTrue(classroom.getTeacherIds().contains(teacher));
        verify(this.classroomRepository).save(classroom);
    }

    @Test
    void addTeacherPropagatesAnUnauthorizedRejectionWithoutSaving() {
        final School    school    = aSchool();
        final Classroom classroom = aClassroom(school);
        final UUID      teacher   = aTeacherAt(school);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(classroom);
        final UUID classroomId = classroom.getId();
        assertThrows(AccessDeniedException.class, () -> this.staffCommands.addTeacher(classroomId, teacher));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void findTeachersReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.views.findSchoolId(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.staffQueries.findTeachers(id, PageRequest.of(0, 20)));
    }

    @Test
    void findTeachersAsksForTheClassroomsTeachingStaff() {
        final UUID                   classroomId = UUID.randomUUID();
        final UUID                   teacherId   = UUID.randomUUID();
        final Pageable               pageable    = PageRequest.of(0, 20);
        final PageImpl<AdultSummary> page        = new PageImpl<>(List.of());
        when(this.views.findSchoolId(classroomId)).thenReturn(Optional.of(UUID.randomUUID()));
        when(this.views.findTeacherIds(classroomId)).thenReturn(Set.of(teacherId));
        when(this.adultDirectory.findTeachers(Set.of(teacherId), pageable)).thenReturn(page);
        assertEquals(Optional.of(page), this.staffQueries.findTeachers(classroomId, pageable));
    }

    @Test
    void removeTeacherReturnsFalseWhenTheyAreNotOnTheTeachingStaff() {
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        assertFalse(this.staffCommands.removeTeacher(classroom.getId(), UUID.randomUUID()));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void removeTeacherAuthorizesBeforeRemovingAndKeepsTheTutor() {
        final Classroom classroom = aClassroom(aSchool());
        final UUID      teacherId = UUID.randomUUID();
        classroom.setTutorId(teacherId);
        classroom.getTeacherIds().add(teacherId);
        when(this.classroomRepository.findById(classroom.getId())).thenReturn(Optional.of(classroom));
        assertTrue(this.staffCommands.removeTeacher(classroom.getId(), teacherId));
        verify(this.policy).authorizeUpdate(classroom);
        verify(this.classroomRepository).save(classroom);
        assertFalse(classroom.getTeacherIds().contains(teacherId));
        assertEquals(teacherId, classroom.getTutorId());
    }

}
