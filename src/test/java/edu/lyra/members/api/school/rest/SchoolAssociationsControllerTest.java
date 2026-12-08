package edu.lyra.members.api.school.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.application.SchoolService;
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
    private SchoolService service;

    @Mock
    private SchoolAdapter adapter;

    private SchoolAssociationsController controller;

    @BeforeEach
    void setUp() {
        this.controller = new SchoolAssociationsController(this.service, this.adapter);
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

}
