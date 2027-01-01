package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdultRoleRevocationServiceTest
        extends AdultServiceFixture {

    @Test
    void revokeParentRoleIsDoneWhenNotAParentAndFalseWhenThereIsNoAdult() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findParentForUpdate(id)).thenReturn(Optional.empty());
        when(this.adultRepository.existsById(id)).thenReturn(true, false);
        assertTrue(this.commands.revokeParentRole(id));
        assertFalse(this.commands.revokeParentRole(id));
        verifyNoInteractions(this.roleRevocation);
    }

    @Test
    void revokeParentRoleAsksTheGuardsAndOnlyClearsTheParentFlag() {
        final Adult adult = anAdult(UUID.randomUUID());
        adult.setParent(true);
        adult.setTeacher(true);
        when(this.adultRepository.findParentForUpdate(adult.getId())).thenReturn(Optional.of(adult));
        assertTrue(this.commands.revokeParentRole(adult.getId()));
        verify(this.roleRevocation).verify(adult.getId(), Role.PARENT);
        assertFalse(adult.isParent());
        assertTrue(adult.isParentRevoked());
        assertTrue(adult.isTeacher());
        verify(this.adultRepository).save(adult);
        verify(this.adultRepository, never()).delete(any());
    }

    @Test
    void revokeTeacherRoleIsDoneWhenNotATeacherAndFalseWhenThereIsNoAdult() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findTeacherForUpdate(id)).thenReturn(Optional.empty());
        when(this.adultRepository.existsById(id)).thenReturn(true, false);
        assertTrue(this.commands.revokeTeacherRole(id));
        assertFalse(this.commands.revokeTeacherRole(id));
        verifyNoInteractions(this.roleRevocation);
    }

    @Test
    void revokeTeacherRoleAsksTheGuardsAndOnlyClearsTheTeacherFlag() {
        final Adult adult = aTeacher();
        adult.setParent(true);
        when(this.adultRepository.findTeacherForUpdate(adult.getId())).thenReturn(Optional.of(adult));
        assertTrue(this.commands.revokeTeacherRole(adult.getId()));
        verify(this.roleRevocation).verify(adult.getId(), Role.TEACHER);
        assertFalse(adult.isTeacher());
        assertTrue(adult.isTeacherRevoked());
        assertTrue(adult.isParent());
        verify(this.adultRepository).save(adult);
        verify(this.adultRepository, never()).delete(any());
    }

    @Test
    void revokingARoleAGuardRefusesChangesNothing() {
        final Adult adult = aTeacher();
        final UUID   id     = adult.getId();
        when(this.adultRepository.findTeacherForUpdate(id)).thenReturn(Optional.of(adult));
        doThrow(new IllegalStateException("still referenced")).when(this.roleRevocation).verify(id, Role.TEACHER);
        assertThrows(IllegalStateException.class, () -> this.commands.revokeTeacherRole(id));
        verify(this.adultRepository, never()).save(any());
        assertTrue(adult.isTeacher());
    }

}
