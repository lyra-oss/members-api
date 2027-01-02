package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateWithoutAPerson;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TeachersOfAnApplicationTest
        extends TeacherServiceFixture {

    @Test
    void listsTheTeachersOfItsSchoolAlone() {
        authenticateWithoutAPerson(TEACHERS_READ);
        final Adult    teacher  = aTeacher();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.scope.teachersOfApplication()).thenReturn(Set.of(teacher.getId()));
        when(this.views.findTeachersByIdIn(Set.of(teacher.getId()), Adult.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.mapper.toView(teacher))));

        final AdultView listed = this.queries.findAll(pageable).getContent().getFirst();
        assertEquals("Marta", listed.name());
        assertNull(listed.mail());
        verify(this.views, never()).findTeachers(any());
    }

    @Test
    void findsATeacherOfItsSchoolAndNoOther() {
        authenticateWithoutAPerson(TEACHERS_READ);
        final Adult teacher = aTeacher();
        final UUID  other   = UUID.randomUUID();
        when(this.scope.teachersOfApplication()).thenReturn(Set.of(teacher.getId()));
        when(this.views.findTeacherById(teacher.getId()))
                .thenReturn(Optional.of(this.mapper.toView(teacher)));

        assertNull(this.queries.findById(teacher.getId()).orElseThrow().mail());
        assertTrue(this.queries.findById(other).isEmpty());
        verify(this.views, never()).findTeacherById(other);
    }
}
