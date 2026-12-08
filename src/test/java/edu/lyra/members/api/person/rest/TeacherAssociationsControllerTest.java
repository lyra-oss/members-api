package edu.lyra.members.api.person.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.person.application.PersonView;
import edu.lyra.members.api.person.application.TeacherService;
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
class TeacherAssociationsControllerTest {

    @Mock
    private TeacherService service;

    @Mock
    private TeacherAdapter adapter;

    private TeacherAssociationsController controller;

    @BeforeEach
    void setUp() {
        this.controller = new TeacherAssociationsController(this.service, this.adapter);
    }

    @Test
    void findBySchoolReturnsThePageWhenFoundAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        final UUID missing = UUID.randomUUID();
        final Pageable pageable = Pageable.unpaged();
        final Page<PersonView> page = Page.empty();
        final PagedModel<TeacherModel> expected = PagedModel.empty();
        when(this.service.findBySchool(id, pageable)).thenReturn(Optional.of(page));
        when(this.service.findBySchool(missing, pageable)).thenReturn(Optional.empty());
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findBySchool(id, pageable).getBody());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.findBySchool(missing, pageable).getStatusCode());
    }

    @Test
    void findByClassroomReturnsThePageWhenFoundAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        final UUID missing = UUID.randomUUID();
        final Pageable pageable = Pageable.unpaged();
        final Page<PersonView> page = Page.empty();
        final PagedModel<TeacherModel> expected = PagedModel.empty();
        when(this.service.findByClassroom(id, pageable)).thenReturn(Optional.of(page));
        when(this.service.findByClassroom(missing, pageable)).thenReturn(Optional.empty());
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findByClassroom(id, pageable).getBody());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.findByClassroom(missing, pageable).getStatusCode());
    }

    @Test
    void findTutorOfReturnsOkWhenFoundAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        final UUID missing = UUID.randomUUID();
        final PersonView view = new PersonView(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        final TeacherModel model = new TeacherModel(UUID.randomUUID(), "Marta", "Ibáñez", "marta.ibanez@example.com");
        when(this.service.findTutorOf(id)).thenReturn(Optional.of(view));
        when(this.service.findTutorOf(missing)).thenReturn(Optional.empty());
        when(this.adapter.toModel(view)).thenReturn(model);
        assertEquals(model, this.controller.findTutorOf(id).getBody());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.findTutorOf(missing).getStatusCode());
    }

}
