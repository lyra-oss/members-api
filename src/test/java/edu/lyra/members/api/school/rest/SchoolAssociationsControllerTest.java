package edu.lyra.members.api.school.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.application.SchoolQueryService;
import edu.lyra.members.api.school.application.SchoolStaffCommandService;
import edu.lyra.members.api.school.application.SchoolView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchoolAssociationsControllerTest {

    @Mock
    private SchoolQueryService service;

    @Mock
    private SchoolStaffCommandService staff;

    @Mock
    private SchoolAdapter adapter;

    private SchoolAssociationsController controller;

    @BeforeEach
    void setUp() {
        this.controller = new SchoolAssociationsController(this.service, this.staff, this.adapter);
    }

    @Test
    void findByTeacherReturnsOkWhenFoundAndNotFoundOtherwise() {
        final UUID        id      = UUID.randomUUID();
        final UUID        missing = UUID.randomUUID();
        final SchoolView  view    = new SchoolView(UUID.randomUUID(), "Gloria Fuertes", null);
        final SchoolModel model   = new SchoolModel(UUID.randomUUID(), "Gloria Fuertes");
        when(this.service.findByTeacher(id)).thenReturn(Optional.of(view));
        when(this.service.findByTeacher(missing)).thenReturn(Optional.empty());
        when(this.adapter.toModel(view)).thenReturn(model);
        assertEquals(model, this.controller.findByTeacher(id).getBody());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.findByTeacher(missing).getStatusCode());
    }

    @Test
    void findByClassroomReturnsOkWhenFoundAndNotFoundOtherwise() {
        final UUID        id      = UUID.randomUUID();
        final UUID        missing = UUID.randomUUID();
        final SchoolView  view    = new SchoolView(UUID.randomUUID(), "Gloria Fuertes", null);
        final SchoolModel model   = new SchoolModel(UUID.randomUUID(), "Gloria Fuertes");
        when(this.service.findByClassroom(id)).thenReturn(Optional.of(view));
        when(this.service.findByClassroom(missing)).thenReturn(Optional.empty());
        when(this.adapter.toModel(view)).thenReturn(model);
        assertEquals(model, this.controller.findByClassroom(id).getBody());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.findByClassroom(missing).getStatusCode());
    }

    @Test
    void assignTeacherReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.staff.assignTeacher(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.assignTeacher(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.assignTeacher(id, teacherId).getStatusCode());
    }

    @Test
    void unassignTeacherReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.staff.unassignTeacher(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.unassignTeacher(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.unassignTeacher(id, teacherId).getStatusCode());
    }

    @Test
    void appointDirectorReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.staff.appointDirector(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.appointDirector(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.appointDirector(id, teacherId).getStatusCode());
    }

    @Test
    void removeDirectorReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.staff.removeDirector(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.removeDirector(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.removeDirector(id).getStatusCode());
    }

}
