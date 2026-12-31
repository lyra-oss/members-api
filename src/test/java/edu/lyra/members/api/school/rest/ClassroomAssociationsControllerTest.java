package edu.lyra.members.api.school.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.application.ClassroomQueryService;
import edu.lyra.members.api.school.application.ClassroomStaffCommandService;
import edu.lyra.members.api.school.application.ClassroomView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassroomAssociationsControllerTest {

    @Mock
    private ClassroomQueryService service;

    @Mock
    private ClassroomStaffCommandService staff;

    @Mock
    private ClassroomAdapter adapter;

    private ClassroomAssociationsController controller;

    @BeforeEach
    void setUp() {
        this.controller = new ClassroomAssociationsController(this.service, this.staff, this.adapter);
    }

    @Test
    void findBySchoolReturnsThePageWhenFoundAndNotFoundOtherwise() {
        final UUID                       id       = UUID.randomUUID();
        final UUID                       missing  = UUID.randomUUID();
        final Pageable                   pageable = Pageable.unpaged();
        final Page<ClassroomView>        page     = Page.empty();
        final PagedModel<ClassroomModel> expected = PagedModel.empty();
        when(this.service.findBySchool(id, pageable)).thenReturn(Optional.of(page));
        when(this.service.findBySchool(missing, pageable)).thenReturn(Optional.empty());
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findBySchool(id, pageable).getBody());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.findBySchool(missing, pageable).getStatusCode());
    }

    @Test
    void addTeacherReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.staff.addTeacher(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.addTeacher(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.addTeacher(id, teacherId).getStatusCode());
    }

    @Test
    void setTutorReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.staff.setTutor(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.setTutor(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.setTutor(id, teacherId).getStatusCode());
    }

    @Test
    void removeTeacherReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.staff.removeTeacher(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.removeTeacher(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.removeTeacher(id, teacherId).getStatusCode());
    }

    @Test
    void removeTutorReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.staff.removeTutor(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.removeTutor(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.removeTutor(id).getStatusCode());
    }

}
