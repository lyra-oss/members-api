package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;

import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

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

class ClassroomsOfAnApplicationTest
        extends ClassroomServiceFixture {

    private final School    own    = aSchool();
    private final Classroom theirs = aClassroom(aSchool());

    private void asItsApplication() {
        authenticateApplicationOf(this.own.getId(), SCHOOLS_READ, TEACHERS_READ, CLASSROOMS_READ);
    }

    @Test
    void listsTheClassroomsOfItsSchoolAlone() {
        this.asItsApplication();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.views.findViewsBySchoolId(this.own.getId(), Classroom.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.mapper.toView(aClassroom(this.own)))));

        assertEquals("A", this.queries.findAll(pageable).getContent().getFirst().group());
        verify(this.views, never()).findViewsBy(any(Pageable.class));
    }

    @Test
    void listsNoClassroomWhenItsTokenNamesNoSchool() {
        authenticateWithoutAPerson(CLASSROOMS_READ);

        assertTrue(this.queries.findAll(PageRequest.of(0, 20)).isEmpty());
        verify(this.views, never()).findViewsBy(any(Pageable.class));
    }

    @Test
    void findsAClassroomOfItsSchoolAndNoOther() {
        this.asItsApplication();
        final Classroom mine = aClassroom(this.own);
        when(this.views.findViewByIdAndSchoolId(mine.getId(), this.own.getId()))
                .thenReturn(Optional.of(this.mapper.toView(mine)));

        assertTrue(this.queries.findById(mine.getId()).isPresent());
        assertTrue(this.queries.findById(this.theirs.getId()).isEmpty());
        verify(this.views, never()).findViewById(any());
    }

    @Test
    void doesNotListTheClassroomsOfAnotherSchool() {
        this.asItsApplication();

        assertTrue(this.queries.findBySchool(this.theirs.getSchool().getId(), PageRequest.of(0, 20)).isEmpty());
        verifyNoInteractions(this.schools, this.views);
    }

    @Test
    void doesNotListTheTeachersOfAnotherSchoolsClassroom() {
        this.asItsApplication();
        when(this.views.findSchoolId(this.theirs.getId())).thenReturn(Optional.of(this.theirs.getSchool().getId()));

        assertTrue(this.staffQueries.findTeachers(this.theirs.getId(), PageRequest.of(0, 20)).isEmpty());
        verifyNoInteractions(this.adultDirectory);
    }

    @Test
    void listsTheTeachersOfItsOwnClassroom() {
        this.asItsApplication();
        final Classroom mine = aClassroom(this.own);
        when(this.views.findSchoolId(mine.getId())).thenReturn(Optional.of(this.own.getId()));
        when(this.views.findTeacherIds(mine.getId())).thenReturn(mine.getTeacherIds());
        when(this.adultDirectory.findTeachers(mine.getTeacherIds(), PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of()));

        assertTrue(this.staffQueries.findTeachers(mine.getId(), PageRequest.of(0, 20)).isPresent());
    }
}
