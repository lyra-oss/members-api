package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SchoolTeachersServiceTest
        extends SchoolServiceFixture {

    @Test
    void assignTeacherReturnsFalseWhenTheSchoolDoesNotExist() {
        final UUID schoolId = UUID.randomUUID();
        when(this.repository.findById(schoolId)).thenReturn(Optional.empty());
        assertFalse(this.staffCommands.assignTeacher(schoolId, UUID.randomUUID()));
        verify(this.staffMemberRepository, never()).save(any());
    }

    @Test
    void assignTeacherReturnsFalseWhenTheAdultIsNotATeacher() {
        final School school = aSchool("Gloria Fuertes");
        final UUID   adult = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.adultDirectory.lockIfTeacher(adult)).thenReturn(false);
        assertFalse(this.staffCommands.assignTeacher(school.getId(), adult));
        verify(this.staffMemberRepository, never()).save(any());
    }

    @Test
    void assignTeacherAddsTheTeacherToTheStaff() {
        final School school  = aSchool("Gloria Fuertes");
        final UUID   teacher = UUID.randomUUID();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.adultDirectory.lockIfTeacher(teacher)).thenReturn(true);
        when(this.staffMemberRepository.findForUpdate(teacher)).thenReturn(Optional.empty());
        assertTrue(this.staffCommands.assignTeacher(school.getId(), teacher));
        verify(this.policy).authorizeStaffAssignment(school, teacher, null);
        final ArgumentCaptor<StaffMember> saved = ArgumentCaptor.forClass(StaffMember.class);
        verify(this.staffMemberRepository).save(saved.capture());
        assertEquals(teacher, saved.getValue().getId());
        assertEquals(school, saved.getValue().getSchool());
    }

    @Test
    void assignTeacherMovesAnExistingStaffMember() {
        final School      school  = aSchool("Gloria Fuertes");
        final UUID        teacher = UUID.randomUUID();
        final StaffMember current = StaffMember.builder().id(teacher).school(aSchool("Montessori Norte")).build();
        when(this.repository.findById(school.getId())).thenReturn(Optional.of(school));
        when(this.adultDirectory.lockIfTeacher(teacher)).thenReturn(true);
        when(this.staffMemberRepository.findForUpdate(teacher)).thenReturn(Optional.of(current));
        assertTrue(this.staffCommands.assignTeacher(school.getId(), teacher));
        verify(this.policy).authorizeStaffAssignment(school, teacher, current);
        verify(this.staffMemberRepository).save(current);
        assertEquals(school, current.getSchool());
    }

    @Test
    void unassignTeacherReturnsFalseWhenTheTeacherWorksElsewhere() {
        final UUID teacher = UUID.randomUUID();
        when(this.staffMemberRepository.findForUpdate(teacher)).thenReturn(
                Optional.of(StaffMember.builder().id(teacher).school(aSchool("Montessori Norte")).build()));
        assertFalse(this.staffCommands.unassignTeacher(UUID.randomUUID(), teacher));
        verify(this.staffMemberRepository, never()).delete(any());
    }

    @Test
    void unassignTeacherAuthorizesBeforeRemovingTheStaffMember() {
        final School      school  = aSchool("Gloria Fuertes");
        final UUID        teacher = UUID.randomUUID();
        final StaffMember current = StaffMember.builder().id(teacher).school(school).build();
        when(this.staffMemberRepository.findForUpdate(teacher)).thenReturn(Optional.of(current));
        assertTrue(this.staffCommands.unassignTeacher(school.getId(), teacher));
        verify(this.policy).authorizeStaffRemoval(current);
        verify(this.staffMemberRepository).delete(current);
    }

    @Test
    void findTeachersReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.repository.existsById(id)).thenReturn(false);
        assertEquals(Optional.empty(), this.staffQueries.findTeachers(id, PageRequest.of(0, 20)));
    }

    @Test
    void findTeachersAsksForTheSchoolsStaff() {
        final UUID                    id       = UUID.randomUUID();
        final UUID                    teacher  = UUID.randomUUID();
        final Pageable                pageable = PageRequest.of(0, 20);
        final PageImpl<AdultSummary> page     = new PageImpl<>(List.of());
        when(this.repository.existsById(id)).thenReturn(true);
        when(this.staffMemberRepository.findTeacherIdsBySchoolId(id)).thenReturn(Set.of(teacher));
        when(this.adultDirectory.findTeachers(Set.of(teacher), pageable)).thenReturn(page);
        assertEquals(Optional.of(page), this.staffQueries.findTeachers(id, pageable));
    }

}
