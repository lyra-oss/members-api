package edu.lyra.members.api.adult.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.application.AdultView;
import edu.lyra.members.api.adult.application.RegisterAdultCommand;
import edu.lyra.members.api.adult.application.TeacherCommandService;
import edu.lyra.members.api.adult.application.TeacherQueryService;
import edu.lyra.members.api.adult.application.UpdateAdultCommand;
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

import static edu.lyra.members.api.ApiRoot.API_PATH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherControllerTest {

    @Mock
    private TeacherQueryService queries;

    @Mock
    private TeacherCommandService commands;

    @Mock
    private TeacherAdapter adapter;

    private TeacherController controller;

    @BeforeEach
    void setUp() {
        this.controller = new TeacherController(this.queries, this.commands, this.adapter);
    }

    @Test
    void findAllReturnsThePagedModels() {
        final Pageable                 pageable = Pageable.unpaged();
        final Page<AdultView>         page     = Page.empty();
        final PagedModel<TeacherModel> expected = PagedModel.empty();
        when(this.queries.findAll(pageable)).thenReturn(page);
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findAll(pageable));
    }

    @Test
    void getReturnsTheModelWhenFound() {
        final AdultView   view  = new AdultView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        final TeacherModel model = new TeacherModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        when(this.queries.findById(view.id())).thenReturn(Optional.of(view));
        when(this.adapter.toModel(view)).thenReturn(model);
        assertEquals(model, this.controller.get(view.id()).getBody());
    }

    @Test
    void getReturnsNotFoundWhenMissing() {
        final UUID id = UUID.randomUUID();
        when(this.queries.findById(id)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.get(id).getStatusCode());
    }

    @Test
    void createReturnsCreatedWithTheSelfLinkAsLocation() {
        final TeacherRequest request = new TeacherRequest("Marta", "Ibáñez", "marta.ibanez@example.com");
        final RegisterAdultCommand command = new RegisterAdultCommand("Marta", "Ibáñez", "marta.ibanez@example.com");
        final AdultView view = new AdultView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        final TeacherModel model = new TeacherModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        model.add(Link.of("http://localhost" + API_PATH + "/teachers/" + view.id()).withSelfRel());
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.register(command)).thenReturn(view);
        when(this.adapter.toModel(view)).thenReturn(model);
        final ResponseEntity<TeacherModel> response = this.controller.create(request);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(String.valueOf(response.getHeaders().getLocation()).endsWith(API_PATH + "/teachers/" + view.id()));
        assertEquals(model, response.getBody());
    }

    @Test
    void updateReturnsNoContentWhenFoundAndNotFoundOtherwise() {
        final UUID                id      = UUID.randomUUID();
        final UUID                missing = UUID.randomUUID();
        final TeacherPatchRequest request = new TeacherPatchRequest(null, "Ruiz", null);
        final UpdateAdultCommand command = new UpdateAdultCommand(null, "Ruiz", null);
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.commands.update(id, command)).thenReturn(Optional.of(new AdultView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com")));
        when(this.commands.update(missing, command)).thenReturn(Optional.empty());
        assertEquals(HttpStatus.NO_CONTENT, this.controller.update(id, request).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.update(missing, request).getStatusCode());
    }

    @Test
    void deleteReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.commands.delete(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.delete(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.delete(id).getStatusCode());
    }

}
