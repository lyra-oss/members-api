package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;

import static edu.lyra.members.api.config.security.Permission.CLASSROOMS_READ;
import static edu.lyra.members.api.config.security.Permission.SCHOOLS_READ;
import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateApplicationOf;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateWithoutAPerson;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SchoolsOfAnApplicationTest
        extends SchoolServiceFixture {

    private final School own   = aSchool("Gloria Fuertes");
    private final School other = aSchool("Cervantes");

    private void asItsApplication() {
        authenticateApplicationOf(this.own.getId(), SCHOOLS_READ, TEACHERS_READ, CLASSROOMS_READ);
    }

    @Test
    void listsItsSchoolAndNoOther() {
        this.asItsApplication();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.repository.findPageById(this.own.getId(), School.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.own)));

        assertEquals("Gloria Fuertes", this.queries.findAll(pageable).getContent().getFirst().name());
        verify(this.repository, never()).findAll(any(Pageable.class));
    }

    @Test
    void listsNothingWhenItsTokenNamesNoSchool() {
        authenticateWithoutAPerson(SCHOOLS_READ);

        assertTrue(this.queries.findAll(PageRequest.of(0, 20)).isEmpty());
        verify(this.repository, never()).findAll(any(Pageable.class));
    }

    @Test
    void findsItsSchoolByIdAndNoOther() {
        this.asItsApplication();
        when(this.repository.findById(this.own.getId())).thenReturn(Optional.of(this.own));
        when(this.repository.findById(this.other.getId())).thenReturn(Optional.of(this.other));

        assertTrue(this.queries.findById(this.own.getId()).isPresent());
        assertTrue(this.queries.findById(this.other.getId()).isEmpty());
    }

    @Test
    void doesNotSayWhereATeacherOfAnotherSchoolWorks() {
        this.asItsApplication();
        final UUID teacher = UUID.randomUUID();
        when(this.staffMemberRepository.findById(teacher))
                .thenReturn(Optional.of(StaffMember.builder().id(teacher).school(this.other).build()));

        assertTrue(this.queries.findByTeacher(teacher).isEmpty());
    }

    @Test
    void doesNotSayWhichSchoolAnotherSchoolsClassroomIsIn() {
        this.asItsApplication();
        final UUID      id        = UUID.randomUUID();
        final Classroom classroom = new Classroom();
        classroom.setSchool(this.other);
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));

        assertTrue(this.queries.findByClassroom(id).isEmpty());
    }

    @Test
    void doesNotListTheTeachersOfAnotherSchool() {
        this.asItsApplication();

        assertTrue(this.staffQueries.findTeachers(this.other.getId(), PageRequest.of(0, 20)).isEmpty());
        verifyNoInteractions(this.repository);
    }
}
