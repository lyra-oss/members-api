package edu.lyra.members.api.teacher.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.teacher.domain.Teacher;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
class TeacherAssociationsController {

    private final TeacherAdapter adapter;
    private final PagedResourcesAssembler<Teacher> pagedAssembler;

    @Operation(summary = "List a school's teachers",
               description = "Returns a page of the teachers of one school.")
    @SecurityRequirement(name = "oauth2", scopes = { "schools.read", "teachers.read" })
    @GetMapping("/schools/{schoolId}/teachers")
    ResponseEntity<PagedModel<TeacherModel>> findBySchool(
            final @PathVariable UUID schoolId,
            final Pageable pageable
    ) {
        log.debug("Listing teachers for school {}, page {}", schoolId, pageable);
        return ResponseEntities.okOrNotFound(this.adapter.findBySchool(schoolId, pageable, this.pagedAssembler));
    }

    @Operation(summary = "List a classroom's teachers",
               description = "Returns a page of the teachers assigned to one classroom.")
    @SecurityRequirement(name = "oauth2", scopes = { "classrooms.read", "teachers.read" })
    @GetMapping("/classrooms/{classroomId}/teachers")
    ResponseEntity<PagedModel<TeacherModel>> findByClassroom(
            final @PathVariable UUID classroomId,
            final Pageable pageable
    ) {
        log.debug("Listing teaching staff for classroom {}, page {}", classroomId, pageable);
        return ResponseEntities.okOrNotFound(this.adapter.findByClassroom(classroomId, pageable, this.pagedAssembler));
    }

    @Operation(summary = "Get a classroom's tutor",
               description = "Returns the teacher who is the tutor of the classroom.")
    @SecurityRequirement(name = "oauth2", scopes = { "classrooms.read", "teachers.read" })
    @GetMapping("/classrooms/{classroomId}/tutor")
    ResponseEntity<TeacherModel> findTutorOf(final @PathVariable UUID classroomId) {
        log.debug("Fetching the tutor of classroom {}", classroomId);
        return ResponseEntities.okOrNotFound(this.adapter.findTutorOf(classroomId));
    }

}
