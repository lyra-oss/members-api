package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.domain.School;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class SchoolServiceTest
        extends SchoolServiceFixture {

    @Test
    void findByIdReturnsEmptyWhenTheSchoolDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.views.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.queries.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheSchoolExists() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.views.findById(id)).thenReturn(Optional.of(this.mapper.toView(school)));
        assertEquals("Gloria Fuertes", this.queries.findById(id).orElseThrow().name());
    }

    @Test
    void findAllReturnsAPageOfViews() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.views.findAll(School.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(this.mapper.toView(aSchool("Gloria Fuertes")))));
        assertEquals("Gloria Fuertes", this.queries.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void findByTeacherReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.views.findByTeacherId(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.queries.findByTeacher(id));
    }

    @Test
    void findByTeacherReturnsTheTeachersSchool() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.views.findByTeacherId(id))
                .thenReturn(Optional.of(this.mapper.toView(school)));
        assertEquals("Gloria Fuertes", this.queries.findByTeacher(id).orElseThrow().name());
    }

    @Test
    void findByClassroomReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.views.findByClassroomId(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.queries.findByClassroom(id));
    }

    @Test
    void findByClassroomReturnsTheClassroomsSchool() {
        final UUID      id        = UUID.randomUUID();
        final School    school    = aSchool("Gloria Fuertes");
        when(this.views.findByClassroomId(id)).thenReturn(Optional.of(this.mapper.toView(school)));
        assertEquals("Gloria Fuertes", this.queries.findByClassroom(id).orElseThrow().name());
    }

}
