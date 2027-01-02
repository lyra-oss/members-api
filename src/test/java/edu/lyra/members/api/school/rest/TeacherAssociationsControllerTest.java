package edu.lyra.members.api.school.rest;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.school.application.ClassroomStaffQueryService;
import edu.lyra.members.api.school.application.SchoolStaffQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.hateoas.PagedModel;

import static edu.lyra.members.api.config.web.ResponseAssertions.assertFoundAndNotFound;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherAssociationsControllerTest {

    @Mock
    private SchoolStaffQueryService schoolService;
    @Mock
    private ClassroomStaffQueryService classroomService;
    @Mock
    private TeacherSummaryAdapter adapter;

    private TeacherAssociationsController controller;

    @BeforeEach
    void setUp() {
        this.controller =
                new TeacherAssociationsController(this.schoolService, this.classroomService, this.adapter);
    }

    @Test
    void findBySchoolReturnsThePageWhenFoundAndNotFoundOtherwise() {
        final UUID                            id       = UUID.randomUUID();
        final Pageable                        pageable = Pageable.unpaged();
        final Page<AdultSummary>             page     = Page.empty();
        final PagedModel<TeacherSummaryModel> expected = PagedModel.empty();
        when(this.schoolService.findTeachers(id, pageable)).thenReturn(Optional.of(page)).thenReturn(Optional.empty());
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertFoundAndNotFound(expected, this.controller.findBySchool(id, pageable),
                               this.controller.findBySchool(id, pageable));
    }

    @Test
    void findByClassroomReturnsThePageWhenFoundAndNotFoundOtherwise() {
        final UUID                            id       = UUID.randomUUID();
        final Pageable                        pageable = Pageable.unpaged();
        final Page<AdultSummary>             page     = Page.empty();
        final PagedModel<TeacherSummaryModel> expected = PagedModel.empty();
        when(this.classroomService.findTeachers(id, pageable)).thenReturn(Optional.of(page)).thenReturn(Optional.empty());
        when(this.adapter.toPagedModel(page)).thenReturn(expected);
        assertFoundAndNotFound(expected, this.controller.findByClassroom(id, pageable),
                               this.controller.findByClassroom(id, pageable));
    }

}
