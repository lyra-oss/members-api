package edu.lyra.members.api.school.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.school.application.ClassroomQueryService;
import edu.lyra.members.api.school.application.ClassroomStaffCommandService;
import edu.lyra.members.api.school.application.ClassroomView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.hateoas.PagedModel;

import static edu.lyra.members.api.config.web.ResponseAssertions.assertFoundAndNotFound;
import static edu.lyra.members.api.config.web.ResponseAssertions.assertNoContentThenNotFound;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassroomAssociationsControllerTest {

    @Mock
    private ClassroomQueryService service;

    @Mock
    private ClassroomStaffCommandService staff;

    @Mock
    private ClassroomAdapter adapter;

    private ClassroomAssociationsController controller;

    @BeforeEach
    void setUp() {
        this.controller = new ClassroomAssociationsController(this.service, this.staff, this.adapter);
    }

    @Test
    void findBySchoolReturnsThePageWhenFoundAndNotFoundOtherwise() {
        final UUID                       id       = UUID.randomUUID();
        final UUID                       missing  = UUID.randomUUID();
        final Pageable                   pageable = Pageable.unpaged();
        final Page<ClassroomView>        page     = Page.empty();
        final PagedModel<ClassroomModel> expected = PagedModel.empty();
        when(this.service.findBySchool(id, pageable)).thenReturn(Optional.of(page));
        when(this.service.findBySchool(missing, pageable)).thenReturn(Optional.empty());
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertFoundAndNotFound(expected, this.controller.findBySchool(id, pageable),
                               this.controller.findBySchool(missing, pageable));
    }

    @Test
    void addTeacherReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.staff.addTeacher(id, teacherId)).thenReturn(true, false);
        assertNoContentThenNotFound(() -> this.controller.addTeacher(id, teacherId));
    }

    @Test
    void setTutorReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.staff.setTutor(id, teacherId)).thenReturn(true, false);
        assertNoContentThenNotFound(() -> this.controller.setTutor(id, teacherId));
    }

    @Test
    void removeTeacherReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id        = UUID.randomUUID();
        final UUID teacherId = UUID.randomUUID();
        when(this.staff.removeTeacher(id, teacherId)).thenReturn(true, false);
        assertNoContentThenNotFound(() -> this.controller.removeTeacher(id, teacherId));
    }

    @Test
    void removeTutorReturnsNoContentWhenDoneAndNotFoundOtherwise() {
        final UUID id = UUID.randomUUID();
        when(this.staff.removeTutor(id)).thenReturn(true, false);
        assertNoContentThenNotFound(() -> this.controller.removeTutor(id));
    }

}
