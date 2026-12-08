package edu.lyra.members.api.person.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.person.application.PersonService;
import edu.lyra.members.api.person.application.PersonView;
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
class PersonControllerTest {

    @Mock
    private PersonService service;

    @Mock
    private PersonAdapter adapter;

    private PersonController controller;

    @BeforeEach
    void setUp() {
        this.controller = new PersonController(this.service, this.adapter);
    }

    @Test
    void findAllReturnsThePagedModels() {
        final Pageable                pageable = Pageable.unpaged();
        final Page<PersonView>        page     = Page.empty();
        final PagedModel<PersonModel> expected = PagedModel.empty();
        when(this.service.findAll(pageable)).thenReturn(page);
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findAll(pageable));
    }

    @Test
    void getReturnsTheModelWhenFound() {
        final PersonView  view  = new PersonView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        final PersonModel model = new PersonModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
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
    void grantParentRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.service.grantParentRole(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.grantParentRole(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.grantParentRole(id).getStatusCode());
    }

    @Test
    void grantTeacherRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.service.grantTeacherRole(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.grantTeacherRole(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.grantTeacherRole(id).getStatusCode());
    }

    @Test
    void revokeParentRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.service.revokeParentRole(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.revokeParentRole(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.revokeParentRole(id).getStatusCode());
    }

    @Test
    void revokeTeacherRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.service.revokeTeacherRole(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.revokeTeacherRole(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.revokeTeacherRole(id).getStatusCode());
    }

}
