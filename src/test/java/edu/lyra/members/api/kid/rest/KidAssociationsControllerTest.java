package edu.lyra.members.api.kid.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.kid.application.KidAssociationsCommandService;
import edu.lyra.members.api.kid.application.KidAssociationsQueryService;
import edu.lyra.members.api.kid.application.KidView;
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
class KidAssociationsControllerTest {

    @Mock
    private KidAssociationsQueryService queries;

    @Mock
    private KidAssociationsCommandService commands;

    @Mock
    private KidAdapter adapter;

    private KidAssociationsController controller;

    @BeforeEach
    void setUp() {
        this.controller = new KidAssociationsController(this.queries, this.commands, this.adapter);
    }

    @Test
    void findByParentReturnsThePageWhenFoundAndNotFoundOtherwise() {
        final UUID                 id       = UUID.randomUUID();
        final UUID                 missing  = UUID.randomUUID();
        final Pageable             pageable = Pageable.unpaged();
        final Page<KidView>        page     = Page.empty();
        final PagedModel<KidModel> expected = PagedModel.empty();
        when(this.queries.findByParent(id, pageable)).thenReturn(Optional.of(page));
        when(this.queries.findByParent(missing, pageable)).thenReturn(Optional.empty());
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findByParent(id, pageable).getBody());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.findByParent(missing, pageable).getStatusCode());
    }

    @Test
    void bindParentReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id    = UUID.randomUUID();
        final UUID kidId = UUID.randomUUID();
        when(this.commands.bindParent(id, kidId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.bindParent(id, kidId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.bindParent(id, kidId).getStatusCode());
    }

    @Test
    void enrollReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id    = UUID.randomUUID();
        final UUID kidId = UUID.randomUUID();
        when(this.commands.enroll(id, kidId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.enroll(id, kidId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.enroll(id, kidId).getStatusCode());
    }

    @Test
    void unenrollReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id    = UUID.randomUUID();
        final UUID kidId = UUID.randomUUID();
        when(this.commands.unenroll(id, kidId)).thenReturn(true, false);
        assertEquals(HttpStatus.NO_CONTENT, this.controller.unenroll(id, kidId).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, this.controller.unenroll(id, kidId).getStatusCode());
    }

    @Test
    void findByClassroomReturnsThePageWhenFoundAndNotFoundOtherwise() {
        final UUID                 schoolId    = UUID.randomUUID();
        final UUID                 classroomId = UUID.randomUUID();
        final Pageable             pageable    = Pageable.unpaged();
        final Page<KidView>        page        = Page.empty();
        final PagedModel<KidModel> expected    = PagedModel.empty();
        when(this.queries.findByClassroom(schoolId, classroomId, pageable))
                .thenReturn(Optional.of(page)).thenReturn(Optional.empty());
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertEquals(expected, this.controller.findByClassroom(schoolId, classroomId, pageable).getBody());
        assertEquals(HttpStatus.NOT_FOUND,
                     this.controller.findByClassroom(schoolId, classroomId, pageable).getStatusCode());
    }

}
