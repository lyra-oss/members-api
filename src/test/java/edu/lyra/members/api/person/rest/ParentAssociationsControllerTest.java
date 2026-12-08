package edu.lyra.members.api.person.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.person.application.ParentService;
import edu.lyra.members.api.person.application.PersonView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParentAssociationsControllerTest {

    @Mock
    private ParentService service;

    @Mock
    private ParentAdapter adapter;

    private ParentAssociationsController controller;

    @BeforeEach
    void setUp() {
        this.controller = new ParentAssociationsController(this.service, this.adapter);
    }

    @Test
    void findByKidReturnsOkWhenFoundAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        final UUID missing = UUID.randomUUID();
        final PersonView view = new PersonView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        final ParentModel model = new ParentModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        when(this.service.findByKid(id)).thenReturn(Optional.of(view));
        when(this.service.findByKid(missing)).thenReturn(Optional.empty());
        when(this.adapter.toModel(view)).thenReturn(model);
        assertEquals(model, this.controller.findByKid(id).getBody());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.findByKid(missing).getStatusCode());
    }

}
