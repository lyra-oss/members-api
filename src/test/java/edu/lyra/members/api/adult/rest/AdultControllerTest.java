package edu.lyra.members.api.adult.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.application.AdultCommandService;
import edu.lyra.members.api.adult.application.AdultQueryService;
import edu.lyra.members.api.adult.application.AdultView;
import edu.lyra.members.api.config.web.ReadControllerFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.http.ResponseEntity;

import static edu.lyra.members.api.config.web.ResponseAssertions.assertNoContentThenNotFound;
import static org.mockito.Mockito.when;

class AdultControllerTest
        extends ReadControllerFixture<AdultView, AdultModel> {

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

    @Override
    protected Reads<AdultView, AdultModel> reads() {
        return new Reads<>(
                () -> new AdultView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com"),
                AdultView::id,
                () -> new AdultModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com"),
                this.queries::findAll, this.queries::findById,
                this.adapter::toPagedModel, this.adapter::toModel,
                this.controller::findAll, this.controller::get);
    }

    @Test
    void grantParentRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.commands.grantParentRole(id)).thenReturn(true, false);
        assertNoContentThenNotFound(() -> this.controller.grantParentRole(id));
    }

    @Test
    void grantTeacherRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.commands.grantTeacherRole(id)).thenReturn(true, false);
        assertNoContentThenNotFound(() -> this.controller.grantTeacherRole(id));
    }

    @Test
    void revokeParentRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.commands.revokeParentRole(id)).thenReturn(true, false);
        assertNoContentThenNotFound(() -> this.controller.revokeParentRole(id));
    }

    @Test
    void revokeTeacherRoleReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.commands.revokeTeacherRole(id)).thenReturn(true, false);
        assertNoContentThenNotFound(() -> this.controller.revokeTeacherRole(id));
    }

}
