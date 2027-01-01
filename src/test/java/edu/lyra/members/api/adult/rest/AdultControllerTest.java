package edu.lyra.members.api.adult.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.application.AdultCommandService;
import edu.lyra.members.api.adult.application.AdultQueryService;
import edu.lyra.members.api.adult.application.AdultView;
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
class AdultControllerTest {

    @Mock
    private AdultQueryService queries;

    @Mock
    private AdultCommandService commands;

    @Mock
    private AdultAdapter adapter;

    private AdultController controller;

    @BeforeEach
    void setUp() {
        this.controller = new AdultController(this.queries, this.commands, this.adapter);
    }

    @Test
    void findAllReturnsThePagedModels() {
        final Pageable                pageable = Pageable.unpaged();
        final Page<AdultView>        page     = Page.empty();
        final PagedModel<AdultModel> expected = PagedModel.empty();
        when(this.queries.findAll(pageable)).thenReturn(page);
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findAll(pageable));
    }

    @Test
    void getReturnsTheModelWhenFound() {
        final AdultView  view  = new AdultView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        final AdultModel model = new AdultModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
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
    void grantParentRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.commands.grantParentRole(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.grantParentRole(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.grantParentRole(id).getStatusCode());
    }

    @Test
    void grantTeacherRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.commands.grantTeacherRole(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.grantTeacherRole(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.grantTeacherRole(id).getStatusCode());
    }

    @Test
    void revokeParentRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.commands.revokeParentRole(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.revokeParentRole(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.revokeParentRole(id).getStatusCode());
    }

    @Test
    void revokeTeacherRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.commands.revokeTeacherRole(id)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.revokeTeacherRole(id).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.revokeTeacherRole(id).getStatusCode());
    }

}
