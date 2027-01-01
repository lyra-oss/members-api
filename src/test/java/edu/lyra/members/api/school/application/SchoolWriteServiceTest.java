package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.domain.School;
import org.junit.jupiter.api.Test;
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

class SchoolWriteServiceTest
        extends SchoolServiceFixture {

    @Test
    void createMapsAndSavesTheCommand() {
        final School saved = aSchool("Gloria Fuertes");
        when(this.repository.save(any(School.class))).thenReturn(saved);
        final SchoolView view = this.commands.create(new SchoolCommand("Gloria Fuertes"));
        assertEquals("Gloria Fuertes", view.name());
        verify(this.policy).authorizeCreate();
    }

    @Test
    void createSavesNothingWhenThePolicyRefuses() {
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeCreate();
        final SchoolCommand command = new SchoolCommand("Gloria Fuertes");
        assertThrows(AccessDeniedException.class, () -> this.commands.create(command));
        verify(this.repository, never()).save(any());
    }

    @Test
    void updateReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.repository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.commands.update(id, new SchoolCommand("New name")));
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Old name");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        when(this.repository.save(school)).thenReturn(school);
        final SchoolView view = this.commands.update(id, new SchoolCommand("New name")).orElseThrow();
        verify(this.policy).authorizeUpdate(school);
        assertEquals("New name", view.name());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Old name");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(school);
        final SchoolCommand command = new SchoolCommand("New name");
        assertThrows(AccessDeniedException.class, () -> this.commands.update(id, command));
        verify(this.repository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.repository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.commands.delete(id));
    }

    @Test
    void deleteAuthorizesBeforeDeleting() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        assertTrue(this.commands.delete(id));
        verify(this.policy).authorizeDelete(school);
        verify(this.repository).delete(school);
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(school);
        assertThrows(AccessDeniedException.class, () -> this.commands.delete(id));
        verify(this.repository, never()).delete(any());
    }

}
