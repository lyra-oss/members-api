package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import edu.lyra.members.api.adult.domain.Adult;

import static edu.lyra.members.api.config.security.Permission.TEACHERS_READ;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateWithoutAPerson;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
        when(this.adultRepository.findByTeacherTrueAndIdIn(Set.of(teacher.getId()), Adult.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(teacher)));

        assertEquals("Marta", this.queries.findAll(pageable).getContent().getFirst().name());
        verify(this.adultRepository, never()).findByTeacherTrue(any());
    }

    @Test
    void findsATeacherOfItsSchoolAndNoOther() {
        authenticateWithoutAPerson(TEACHERS_READ);
        final Adult teacher = aTeacher();
        final UUID  other   = UUID.randomUUID();
        when(this.scope.teachersOfApplication()).thenReturn(Set.of(teacher.getId()));
        when(this.adultRepository.findByIdAndTeacherTrue(teacher.getId())).thenReturn(Optional.of(teacher));

        assertTrue(this.queries.findById(teacher.getId()).isPresent());
        assertTrue(this.queries.findById(other).isEmpty());
        verify(this.adultRepository, never()).findByIdAndTeacherTrue(other);
    }
}
