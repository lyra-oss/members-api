package edu.lyra.members.api.school.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.school.application.ClassroomStaffQueryService;
import edu.lyra.members.api.school.application.SchoolStaffQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
class TeacherAssociationsController {

    private final SchoolStaffQueryService    schoolStaff;
    private final ClassroomStaffQueryService classroomStaff;
    private final TeacherSummaryAdapter      adapter;

    @Operation(summary = "List a school's teachers",
               description = "Returns a page of the teachers of one school. Only a teacher or an admin gets their " +
                             "e-mail addresses and may sort by mail: for anyone else, sort=mail is a 400.")
    @SecurityRequirement(name = "oauth2", scopes = { "schools.read", "teachers.read" })
    @GetMapping("/schools/{schoolId}/teachers")
    ResponseEntity<PagedModel<TeacherSummaryModel>> findBySchool(
            final @PathVariable UUID schoolId,
            final Pageable pageable
    ) {
        log.debug("Listing teachers for school {}, page {}", schoolId, pageable);
        return ResponseEntities.okOrNotFound(
                this.schoolStaff.findTeachers(schoolId, pageable).map(this.adapter::toPagedModel));
    }

    @Operation(summary = "List a classroom's teachers",
               description = "Returns a page of the teachers assigned to one classroom. Only a teacher or an admin " +
                             "gets their e-mail addresses and may sort by mail: for anyone else, sort=mail is a 400.")
    @SecurityRequirement(name = "oauth2", scopes = { "classrooms.read", "teachers.read" })
    @GetMapping("/classrooms/{classroomId}/teachers")
    ResponseEntity<PagedModel<TeacherSummaryModel>> findByClassroom(
            final @PathVariable UUID classroomId,
            final Pageable pageable
    ) {
        log.debug("Listing teaching staff for classroom {}, page {}", classroomId, pageable);
        return ResponseEntities.okOrNotFound(
                this.classroomStaff.findTeachers(classroomId, pageable).map(this.adapter::toPagedModel));
    }

}
