package edu.lyra.members.api.school.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.school.application.SchoolQueryService;
import edu.lyra.members.api.school.application.SchoolStaffCommandService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
class SchoolAssociationsController {

    private final SchoolQueryService        service;
    private final SchoolStaffCommandService staff;
    private final SchoolAdapter             adapter;

    @Operation(summary = "Get a teacher's school",
               description = "Returns the school the teacher belongs to.")
    @SecurityRequirement(name = "oauth2", scopes = { "teachers.read", "schools.read" })
    @GetMapping("/teachers/{teacherId}/school")
    ResponseEntity<SchoolModel> findByTeacher(final @PathVariable UUID teacherId) {
        log.debug("Fetching the school of teacher {}", teacherId);
        return ResponseEntities.okOrNotFound(this.service.findByTeacher(teacherId).map(this.adapter::toModel));
    }

    @Operation(summary = "Get a classroom's school",
               description = "Returns the school the classroom belongs to.")
    @SecurityRequirement(name = "oauth2", scopes = { "classrooms.read", "schools.read" })
    @GetMapping("/classrooms/{classroomId}/school")
    ResponseEntity<SchoolModel> findByClassroom(final @PathVariable UUID classroomId) {
        log.debug("Fetching the school of classroom {}", classroomId);
        return ResponseEntities.okOrNotFound(this.service.findByClassroom(classroomId).map(this.adapter::toModel));
    }

    @Operation(summary = "Assign a teacher to a school",
               description = "Makes the school the teacher's workplace. While they have no school, the teacher or " +
                             "the school's director can do it; an admin can also move them from another one.")
    @ApiResponse(responseCode = "409", description = "The teacher directs another school or is in a classroom there")
    @SecurityRequirement(name = "oauth2", scopes = "teachers.update")
    @PutMapping("/schools/{id}/teachers/{teacherId}")
    ResponseEntity<Void> assignTeacher(final @PathVariable UUID id, final @PathVariable UUID teacherId) {
        log.debug("Assigning teacher {} to school {}", teacherId, id);
        return ResponseEntities.noContentOrNotFound(this.staff.assignTeacher(id, teacherId));
    }

    @Operation(summary = "Remove a teacher from a school",
               description = "Removes the teacher from the school's staff, for an admin, that teacher or the " +
                             "school's director. Fails while they direct the school or are assigned to a classroom.")
    @ApiResponse(responseCode = "409", description = "The teacher directs the school or is in a classroom")
    @SecurityRequirement(name = "oauth2", scopes = "teachers.update")
    @DeleteMapping("/schools/{id}/teachers/{teacherId}")
    ResponseEntity<Void> unassignTeacher(final @PathVariable UUID id, final @PathVariable UUID teacherId) {
        log.debug("Removing teacher {} from school {}", teacherId, id);
        return ResponseEntities.noContentOrNotFound(this.staff.unassignTeacher(id, teacherId));
    }

    @Operation(summary = "Appoint a school's director",
               description = "Makes a member of the school's staff its director, replacing the previous " +
                             "one. Admin only.")
    @ApiResponse(responseCode = "422", description = "The teacher does not work at the school")
    @SecurityRequirement(name = "oauth2", scopes = "schools.update")
    @PutMapping("/schools/{id}/director/{teacherId}")
    ResponseEntity<Void> appointDirector(final @PathVariable UUID id, final @PathVariable UUID teacherId) {
        log.debug("Appointing teacher {} director of school {}", teacherId, id);
        return ResponseEntities.noContentOrNotFound(this.staff.appointDirector(id, teacherId));
    }

    @Operation(summary = "Remove a school's director",
               description = "Leaves the school without a director. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = "schools.update")
    @DeleteMapping("/schools/{id}/director")
    ResponseEntity<Void> removeDirector(final @PathVariable UUID id) {
        log.debug("Removing the director of school {}", id);
        return ResponseEntities.noContentOrNotFound(this.staff.removeDirector(id));
    }

}
