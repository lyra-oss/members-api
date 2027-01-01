package edu.lyra.members.api.adult.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdultRoleGrantServiceTest
        extends AdultServiceFixture {

    @Test
    void grantParentRoleReturnsFalseWhenAdultMissing() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.commands.grantParentRole(id));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void grantParentRoleFlagsTheAdultAndKeepsTheTeacherRole() {
        final Adult adult = anAdult(UUID.randomUUID());
        adult.setTeacher(true);
        adult.setParentRevoked(true);
        when(this.adultRepository.findById(adult.getId())).thenReturn(Optional.of(adult));
        assertTrue(this.commands.grantParentRole(adult.getId()));
        assertTrue(adult.isParent());
        assertFalse(adult.isParentRevoked());
        assertTrue(adult.isTeacher());
        verify(this.adultRepository).save(adult);
    }

    @Test
    void grantTeacherRoleReturnsFalseWhenAdultMissing() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.commands.grantTeacherRole(id));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void grantTeacherRoleFlagsTheAdultAndKeepsTheParentRole() {
        final Adult adult = anAdult(UUID.randomUUID());
        adult.setParent(true);
        adult.setTeacherRevoked(true);
        when(this.adultRepository.findById(adult.getId())).thenReturn(Optional.of(adult));
        assertTrue(this.commands.grantTeacherRole(adult.getId()));
        assertTrue(adult.isTeacher());
        assertFalse(adult.isTeacherRevoked());
        assertTrue(adult.isParent());
        verify(this.adultRepository).save(adult);
    }

}
