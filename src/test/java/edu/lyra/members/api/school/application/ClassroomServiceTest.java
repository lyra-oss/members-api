package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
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

class ClassroomServiceTest
        extends ClassroomServiceFixture {

    @Test
    void findByIdReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.views.findViewById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.queries.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheClassroomExists() {
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = aClassroom(aSchool());
        when(this.views.findViewById(id)).thenReturn(Optional.of(this.mapper.toView(classroom)));
        assertEquals(3, this.queries.findById(id).orElseThrow().course());
    }

    @Test
    void findAllReturnsAPageOfViews() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.views.findViewsBy(Classroom.ORDER.of(pageable))).thenReturn(
                new PageImpl<>(List.of(this.mapper.toView(aClassroom(aSchool())))));
        assertEquals("A", this.queries.findAll(pageable).getContent().getFirst().group());
    }

    @Test
    void updateReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.commands.update(id, new UpdateClassroomCommand(4, "B")));
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        when(this.classroomRepository.save(classroom)).thenReturn(classroom);
        final ClassroomView view = this.commands.update(id, new UpdateClassroomCommand(4, "B")).orElseThrow();
        verify(this.policy).authorizeUpdate(classroom);
        assertEquals(4, view.course());
        assertEquals("B", view.group());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(classroom);
        final UpdateClassroomCommand command = new UpdateClassroomCommand(4, "B");
        assertThrows(AccessDeniedException.class, () -> this.commands.update(id, command));
        verify(this.classroomRepository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findForUpdate(id)).thenReturn(Optional.empty());
        assertFalse(this.commands.delete(id));
    }

    @Test
    void deleteAuthorizesBeforeDeleting() {
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findForUpdate(id)).thenReturn(Optional.of(classroom));
        assertTrue(this.commands.delete(id));
        verify(this.policy).authorizeDelete(classroom);
        verify(this.classroomRepository).delete(classroom);
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = aClassroom(aSchool());
        when(this.classroomRepository.findForUpdate(id)).thenReturn(Optional.of(classroom));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(classroom);
        assertThrows(AccessDeniedException.class, () -> this.commands.delete(id));
        verify(this.classroomRepository, never()).delete(any());
    }

    @Test
    void findBySchoolReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID schoolId = UUID.randomUUID();
        when(this.schools.existsById(schoolId)).thenReturn(false);
        assertEquals(Optional.empty(), this.queries.findBySchool(schoolId, PageRequest.of(0, 20)));
    }

    @Test
    void findBySchoolReturnsThePagedClassrooms() {
        final School   school   = aSchool();
        final UUID     schoolId = school.getId();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.schools.existsById(schoolId)).thenReturn(true);
        when(this.views.findViewsBySchoolId(schoolId, Classroom.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.mapper.toView(aClassroom(school)))));
        assertEquals(3, this.queries.findBySchool(schoolId, pageable).orElseThrow().getContent().getFirst().course());
    }

}
