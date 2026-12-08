package edu.lyra.members.api.school.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.application.ClassroomService;
import edu.lyra.members.api.school.application.ClassroomView;
import edu.lyra.members.api.school.application.CreateClassroomCommand;
import edu.lyra.members.api.school.application.UpdateClassroomCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassroomControllerTest {

    @Mock
    private ClassroomService service;

    @Mock
    private ClassroomAdapter adapter;

    private ClassroomController controller;

    @BeforeEach
    void setUp() {
        this.controller = new ClassroomController(this.service, this.adapter);
    }

    @Test
    void findAllReturnsThePagedModels() {
        final Pageable                   pageable = Pageable.unpaged();
        final Page<ClassroomView>        page     = Page.empty();
        final PagedModel<ClassroomModel> expected = PagedModel.empty();
        when(this.service.findAll(pageable)).thenReturn(page);
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findAll(pageable));
    }

    @Test
    void getReturnsTheModelWhenFound() {
        final ClassroomView  view  = new ClassroomView(UUID.randomUUID(), 3, "A", null);
        final ClassroomModel model = new ClassroomModel(UUID.randomUUID(), 3, "A");
        when(this.service.findById(view.id())).thenReturn(Optional.of(view));
        when(this.adapter.toModel(view)).thenReturn(model);
        assertEquals(model, this.controller.get(view.id()).getBody());
    }

    @Test
    void getReturnsNotFoundWhenMissing() {
        final UUID id = UUID.randomUUID();
        when(this.service.findById(id)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.get(id).getStatusCode());
    }

    @Test
    void createReturnsCreatedWithTheSelfLinkAsLocation() {
        final ClassroomRequest       request = new ClassroomRequest(3, "A", UUID.randomUUID(), null);
        final CreateClassroomCommand command = new CreateClassroomCommand(3, "A", UUID.randomUUID(), null);
        final ClassroomView          view    = new ClassroomView(UUID.randomUUID(), 3, "A", null);
        final ClassroomModel         model   = new ClassroomModel(UUID.randomUUID(), 3, "A");
        model.add(Link.of("http://localhost/v0/classrooms/" + view.id()).withSelfRel());
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.service.create(command)).thenReturn(view);
        when(this.adapter.toModel(view)).thenReturn(model);
        final ResponseEntity<ClassroomModel> response = this.controller.create(request);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(String.valueOf(response.getHeaders().getLocation()).endsWith("/v0/classrooms/" + view.id()));
        assertEquals(model, response.getBody());
    }

    @Test
    void updateReturnsNoContentWhenFoundAndNotFoundOtherwise() {
        final UUID                   id      = UUID.randomUUID();
        final UUID                   missing = UUID.randomUUID();
        final ClassroomPatchRequest  request = new ClassroomPatchRequest(4, "B");
        final UpdateClassroomCommand command = new UpdateClassroomCommand(4, "B");
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.service.update(id, command)).thenReturn(Optional.of(new ClassroomView(UUID.randomUUID(), 3, "A", null)));
        when(this.service.update(missing, command)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NO_CONTENT, this.controller.update(id, request).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.update(missing, request).getStatusCode());
    }

    @Test
    void deleteReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.service.delete(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.delete(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.delete(id).getStatusCode());
    }

    @Test
    void addTeacherReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.service.addTeacher(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.addTeacher(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.addTeacher(id, teacherId).getStatusCode());
    }

    @Test
    void setTutorReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.service.setTutor(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.setTutor(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.setTutor(id, teacherId).getStatusCode());
    }

    @Test
    void removeTeacherReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.service.removeTeacher(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.removeTeacher(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.removeTeacher(id, teacherId).getStatusCode());
    }

    @Test
    void removeTutorReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.service.removeTutor(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.removeTutor(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.removeTutor(id).getStatusCode());
    }

}
