package edu.lyra.members.api.classroom.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.classroom.application.ClassroomService;
import edu.lyra.members.api.classroom.application.ClassroomView;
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
class ClassroomAssociationsControllerTest {

    @Mock
    private ClassroomService service;

    @Mock
    private ClassroomAdapter adapter;

    private ClassroomAssociationsController controller;

    @BeforeEach
    void setUp() {
        this.controller = new ClassroomAssociationsController(this.service, this.adapter);
    }

    @Test
    void findByKidReturnsOkWhenFoundAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        final UUID missing = UUID.randomUUID();
        final ClassroomView view = new ClassroomView(UUID.randomUUID(), 3, "A");
        final ClassroomModel model = new ClassroomModel(UUID.randomUUID(), 3, "A");
        when(this.service.findByKid(id)).thenReturn(Optional.of(view));
        when(this.service.findByKid(missing)).thenReturn(Optional.empty());
        when(this.adapter.toModel(view)).thenReturn(model);
        assertEquals(model, this.controller.findByKid(id).getBody());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.findByKid(missing).getStatusCode());
    }

    @Test
    void findBySchoolReturnsThePageWhenFoundAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        final UUID missing = UUID.randomUUID();
        final Pageable pageable = Pageable.unpaged();
        final Page<ClassroomView> page = Page.empty();
        final PagedModel<ClassroomModel> expected = PagedModel.empty();
        when(this.service.findBySchool(id, pageable)).thenReturn(Optional.of(page));
        when(this.service.findBySchool(missing, pageable)).thenReturn(Optional.empty());
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findBySchool(id, pageable).getBody());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.findBySchool(missing, pageable).getStatusCode());
    }

}
