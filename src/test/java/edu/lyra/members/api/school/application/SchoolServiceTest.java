package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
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
        when(this.repository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheSchoolExists() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.repository.findById(id)).thenReturn(Optional.of(school));
        assertEquals("Gloria Fuertes", this.service.findById(id).orElseThrow().name());
    }

    @Test
    void findAllReturnsAPageOfViews() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.repository.findAll(School.ORDER.of(pageable)))
                .thenReturn(new PageImpl<>(List.of(aSchool("Gloria Fuertes"))));
        assertEquals("Gloria Fuertes", this.service.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void findByTeacherReturnsEmptyWhenTheTeacherDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.staffMemberRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findByTeacher(id));
    }

    @Test
    void findByTeacherReturnsTheTeachersSchool() {
        final UUID   id     = UUID.randomUUID();
        final School school = aSchool("Gloria Fuertes");
        when(this.staffMemberRepository.findById(id))
                .thenReturn(Optional.of(StaffMember.builder().id(id).school(school).build()));
        assertEquals("Gloria Fuertes", this.service.findByTeacher(id).orElseThrow().name());
    }

    @Test
    void findByClassroomReturnsEmptyWhenTheClassroomDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findByClassroom(id));
    }

    @Test
    void findByClassroomReturnsTheClassroomsSchool() {
        final UUID      id        = UUID.randomUUID();
        final School    school    = aSchool("Gloria Fuertes");
        final Classroom classroom = new Classroom();
        classroom.setSchool(school);
        when(this.classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        assertEquals("Gloria Fuertes", this.service.findByClassroom(id).orElseThrow().name());
    }

}
