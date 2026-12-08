package edu.lyra.members.api.person.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.person.application.ParentService;
import edu.lyra.members.api.person.application.PersonView;
import edu.lyra.members.api.person.application.RegisterPersonCommand;
import edu.lyra.members.api.person.application.UpdatePersonCommand;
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
class ParentControllerTest {

    @Mock
    private ParentService service;

    @Mock
    private ParentAdapter adapter;

    private ParentController controller;

    @BeforeEach
    void setUp() {
        this.controller = new ParentController(this.service, this.adapter);
    }

    @Test
    void findAllReturnsThePagedModels() {
        final Pageable             pageable = Pageable.unpaged();
        final Page<PersonView>          page     = Page.empty();
        final PagedModel<ParentModel> expected = PagedModel.empty();
        when(this.service.findAll(pageable)).thenReturn(page);
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findAll(pageable));
    }

    @Test
    void getReturnsTheModelWhenFound() {
        final PersonView  view  = new PersonView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        final ParentModel model = new ParentModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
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
        final ParentRequest request = new ParentRequest("Marta", "Ibáñez", "marta.ibanez@example.com");
        final RegisterPersonCommand command = new RegisterPersonCommand("Marta", "Ibáñez", "marta.ibanez@example.com");
        final PersonView view = new PersonView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        final ParentModel model = new ParentModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        model.add(Link.of("http://localhost/v0/parents/" + view.id()).withSelfRel());
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.service.register(command)).thenReturn(view);
        when(this.adapter.toModel(view)).thenReturn(model);
        final ResponseEntity<ParentModel> response = this.controller.create(request);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertTrue(String.valueOf(response.getHeaders().getLocation()).endsWith("/v0/parents/" + view.id()));
        assertEquals(model, response.getBody());
    }

    @Test
    void updateReturnsNoContentWhenFoundAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        final UUID missing = UUID.randomUUID();
        final ParentPatchRequest request = new ParentPatchRequest(null, "Ruiz", null);
        final UpdatePersonCommand command = new UpdatePersonCommand(null, "Ruiz", null);
        when(this.adapter.toCommand(request)).thenReturn(command);
        when(this.service.update(id, command)).thenReturn(Optional.of(new PersonView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com")));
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
    void bindKidReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        final UUID kidId = UUID.randomUUID();
        when(this.service.bindKid(id, kidId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.bindKid(id, kidId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.bindKid(id, kidId).getStatusCode());
    }

}
