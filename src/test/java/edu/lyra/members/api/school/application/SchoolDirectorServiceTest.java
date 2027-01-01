package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.exceptions.DirectorNotOnStaffException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SchoolDirectorServiceTest
        extends SchoolServiceFixture {

    @Test
    void appointDirectorReturnsFalseWhenTheSchoolOrTheTeacherIsMissing() {
        final School school = aSchool("Gloria Fuertes");
        final UUID   adult = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.empty()).thenReturn(Optional.of(school));
        assertFalse(this.staffCommands.appointDirector(school.getId(), adult));
        assertFalse(this.staffCommands.appointDirector(school.getId(), adult));
        verify(this.repository, never()).save(any());
    }

    @Test
    void appointDirectorRefusesSomeoneWhoDoesNotWorkThere() {
        final School school  = aSchool("Gloria Fuertes");
        final UUID   teacher = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.adultDirectory.lockIfTeacher(teacher)).thenReturn(true);
        when(this.staffMemberRepository.findForShare(teacher)).thenReturn(
                Optional.of(StaffMember.builder().id(teacher).school(aSchool("Montessori Norte")).build()));
        final UUID schoolId = school.getId();
        assertThrows(DirectorNotOnStaffException.class, () -> this.staffCommands.appointDirector(schoolId, teacher));
        verify(this.repository, never()).save(any());
    }

    @Test
    void appointDirectorAuthorizesAndRecordsTheDirector() {
        final School school  = aSchool("Gloria Fuertes");
        final UUID   teacher = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.adultDirectory.lockIfTeacher(teacher)).thenReturn(true);
        when(this.staffMemberRepository.findForShare(teacher))
                .thenReturn(Optional.of(StaffMember.builder().id(teacher).school(school).build()));
        assertTrue(this.staffCommands.appointDirector(school.getId(), teacher));
        verify(this.policy).authorizeDirectorChange(school);
        verify(this.repository).save(school);
        assertEquals(teacher, school.getDirectorId());
    }

    @Test
    void removeDirectorIsDoneWhenThereIsNone() {
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        assertTrue(this.staffCommands.removeDirector(school.getId()));
        verify(this.policy).authorizeDirectorChange(school);
    }

    @Test
    void removeDirectorReturnsFalseWhenThereIsNoSchool() {
        assertFalse(this.staffCommands.removeDirector(UUID.randomUUID()));
        verify(this.repository, never()).save(any());
    }

    @Test
    void removeDirectorAuthorizesAndClearsTheDirector() {
        final School school = aSchool("Gloria Fuertes");
        school.setDirectorId(UUID.randomUUID());
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        assertTrue(this.staffCommands.removeDirector(school.getId()));
        verify(this.policy).authorizeDirectorChange(school);
        verify(this.repository).save(school);
        assertNull(school.getDirectorId());
    }

}
