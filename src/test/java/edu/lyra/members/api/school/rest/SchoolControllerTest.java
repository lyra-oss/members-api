package edu.lyra.members.api.school.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.application.SchoolCommand;
import edu.lyra.members.api.school.application.SchoolService;
import edu.lyra.members.api.school.application.SchoolView;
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
class SchoolControllerTest {

    @Mock
    private SchoolService service;

    @Mock
    private SchoolAdapter adapter;

    private SchoolController controller;

    @BeforeEach
    void setUp() {
        this.controller = new SchoolController(this.service, this.adapter);
    }

    @Test
    void findAllReturnsThePagedModels() {
        final Pageable                pageable = Pageable.unpaged();
        final Page<SchoolView>        page     = Page.empty();
        final PagedModel<SchoolModel> expected = PagedModel.empty();
        when(this.service.findAll(pageable)).thenReturn(page);
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findAll(pageable));
    }

    @Test
    void getReturnsTheModelWhenFound() {
        final SchoolView  view  = new SchoolView(UUID.randomUUID(), "Gloria Fuertes", null);
        final SchoolModel model = new SchoolModel(UUID.randomUUID(), "Gloria Fuertes");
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
        final SchoolRequest request = new SchoolRequest("Gloria Fuertes");
        final SchoolCommand command = new SchoolCommand("Gloria Fuertes");
        final SchoolView    view    = new SchoolView(UUID.randomUUID(), "Gloria Fuertes", null);
        final SchoolModel   model   = new SchoolModel(UUID.randomUUID(), "Gloria Fuertes");
        model.add(Link.of("http://localhost/v0/schools/" + view.id()).withSelfRel());
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.service.create(command)).thenReturn(view);
        when(this.adapter.toModel(view)).thenReturn(model);
        final ResponseEntity<SchoolModel> response = this.controller.create(request);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(String.valueOf(response.getHeaders().getLocation()).endsWith("/v0/schools/" + view.id()));
        assertEquals(model, response.getBody());
    }

    @Test
    void updateReturnsNoContentWhenFoundAndNotFoundOtherwise() {
        final UUID          id      = UUID.randomUUID();
        final UUID          missing = UUID.randomUUID();
        final SchoolRequest request = new SchoolRequest("Gloria Fuertes");
        final SchoolCommand command = new SchoolCommand("Gloria Fuertes");
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.service.update(id, command)).thenReturn(Optional.of(new SchoolView(UUID.randomUUID(), "Gloria Fuertes", null)));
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
    void assignTeacherReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.service.assignTeacher(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.assignTeacher(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.assignTeacher(id, teacherId).getStatusCode());
    }

    @Test
    void unassignTeacherReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.service.unassignTeacher(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.unassignTeacher(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.unassignTeacher(id, teacherId).getStatusCode());
    }

    @Test
    void appointDirectorReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.service.appointDirector(id, teacherId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.appointDirector(id, teacherId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.appointDirector(id, teacherId).getStatusCode());
    }

    @Test
    void removeDirectorReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.service.removeDirector(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.removeDirector(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.removeDirector(id).getStatusCode());
    }

}
