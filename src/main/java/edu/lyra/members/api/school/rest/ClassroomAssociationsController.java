package edu.lyra.members.api.school.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.school.application.ClassroomQueryService;
import edu.lyra.members.api.school.application.ClassroomStaffCommandService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
class ClassroomAssociationsController {

    private final ClassroomQueryService        service;
    private final ClassroomStaffCommandService staff;
    private final ClassroomAdapter             adapter;

    @Operation(summary = "List a school's classrooms",
               description = "Returns a page of the classrooms of one school.")
    @SecurityRequirement(name = "oauth2", scopes = { "schools.read", "classrooms.read" })
    @GetMapping("/schools/{schoolId}/classrooms")
    ResponseEntity<PagedModel<ClassroomModel>> findBySchool(
            final @PathVariable UUID schoolId,
            final Pageable pageable
    ) {
        log.debug("Listing classrooms for school {}, page {}", schoolId, pageable);
        return ResponseEntities.okOrNotFound(
                this.service.findBySchool(schoolId, pageable).map(this.adapter::toPagedModel));
    }

    @Operation(summary = "Add a teacher to a classroom",
               description = "Assigns a teacher to the classroom, for an admin, its tutor or the school's director. " +
                             "The teacher must belong to the classroom's school.")
    @ApiResponse(responseCode = "422", description = "The teacher does not belong to the classroom's school")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.update")
    @PutMapping("/classrooms/{id}/teachers/{teacherId}")
    ResponseEntity<Void> addTeacher(final @PathVariable UUID id, final @PathVariable UUID teacherId) {
        log.debug("Adding teacher {} to classroom {}", teacherId, id);
        return ResponseEntities.noContentOrNotFound(this.staff.addTeacher(id, teacherId));
    }

    @Operation(summary = "Set a classroom's tutor",
               description = "Makes a teacher the classroom's tutor, for an admin, its current tutor or the school's " +
                             "director. The teacher must belong to the classroom's school.")
    @ApiResponse(responseCode = "422", description = "The teacher does not belong to the classroom's school")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.update")
    @PutMapping("/classrooms/{id}/tutor/{teacherId}")
    ResponseEntity<Void> setTutor(final @PathVariable UUID id, final @PathVariable UUID teacherId) {
        log.debug("Setting teacher {} as tutor of classroom {}", teacherId, id);
        return ResponseEntities.noContentOrNotFound(this.staff.setTutor(id, teacherId));
    }

    @Operation(summary = "Remove a teacher from a classroom",
               description = "Takes the teacher off the classroom's teaching staff, for an admin, its tutor or the " +
                             "school's director. Does not change its tutor.")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.update")
    @DeleteMapping("/classrooms/{id}/teachers/{teacherId}")
    ResponseEntity<Void> removeTeacher(final @PathVariable UUID id, final @PathVariable UUID teacherId) {
        log.debug("Removing teacher {} from classroom {}", teacherId, id);
        return ResponseEntities.noContentOrNotFound(this.staff.removeTeacher(id, teacherId));
    }

    @Operation(summary = "Remove a classroom's tutor",
               description = "Leaves the classroom without a tutor, for an admin, that tutor or the school's director.")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.update")
    @DeleteMapping("/classrooms/{id}/tutor")
    ResponseEntity<Void> removeTutor(final @PathVariable UUID id) {
        log.debug("Removing the tutor of classroom {}", id);
        return ResponseEntities.noContentOrNotFound(this.staff.removeTutor(id));
    }

}
