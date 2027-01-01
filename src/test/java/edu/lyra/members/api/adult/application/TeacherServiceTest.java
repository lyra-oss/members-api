package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TeacherServiceTest
        extends TeacherServiceFixture {

    @Test
    void findByIdReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.views.findTeacherById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.queries.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheTeacherExists() {
        final Adult teacher = aTeacher();
        when(this.views.findTeacherById(teacher.getId())).thenReturn(Optional.of(this.mapper.toView(teacher)));
        assertEquals("Marta", this.queries.findById(teacher.getId()).orElseThrow().name());
    }

    @Test
    void findAllReturnsAPageOfTeachers() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.views.findTeachers(Adult.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.mapper.toView(aTeacher()))));
        assertEquals("Marta", this.queries.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void aCallerWhoIsNoTeacherReadsNoMail() {
        final Adult    teacher  = aTeacher();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.views.findTeacherById(teacher.getId())).thenReturn(Optional.of(this.mapper.toView(teacher)));
        when(this.views.findTeachers(Adult.ORDER_WITHOUT_MAIL.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.mapper.toView(teacher))));

        assertNull(this.queries.findById(teacher.getId()).orElseThrow().mail());
        assertNull(this.queries.findAll(pageable).getContent().getFirst().mail());
    }

    @Test
    void deleteReturnsFalseWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findTeacherForUpdate(id)).thenReturn(Optional.empty());
        assertFalse(this.commands.delete(id));
    }

    @Test
    void deleteAuthorizesAndOnlyRemovesTheTeacherRole() {
        final Adult teacher = aTeacher();
        teacher.setParent(true);
        when(this.adultRepository.findTeacherForUpdate(teacher.getId())).thenReturn(Optional.of(teacher));
        assertTrue(this.commands.delete(teacher.getId()));
        verify(this.policy).authorizeDelete(teacher);
        verify(this.adultRepository).save(teacher);
        verify(this.adultRepository, never()).delete(any());
        assertFalse(teacher.isTeacher());
        assertTrue(teacher.isParent());
    }

    @Test
    void deleteRemembersWhetherAnAdminRemovedTheRole() {
        final Adult teacher = aTeacher();
        when(this.adultRepository.findTeacherForUpdate(teacher.getId())).thenReturn(Optional.of(teacher));
        authenticateAs(teacher.getId());
        this.commands.delete(teacher.getId());
        assertFalse(teacher.isTeacherRevoked());
        authenticateAs(UUID.randomUUID(), "admin");
        this.commands.delete(teacher.getId());
        assertTrue(teacher.isTeacherRevoked());
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final Adult teacher = aTeacher();
        when(this.adultRepository.findTeacherForUpdate(teacher.getId())).thenReturn(Optional.of(teacher));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(teacher);
        final UUID id = teacher.getId();
        assertThrows(AccessDeniedException.class, () -> this.commands.delete(id));
        verify(this.adultRepository, never()).save(any());
        assertTrue(teacher.isTeacher());
    }

}
