package edu.lyra.members.api.kid.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.kid.application.KidAssociationsCommandService;
import edu.lyra.members.api.kid.application.KidAssociationsQueryService;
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
class KidAssociationsController {

    private final KidAssociationsQueryService   queries;
    private final KidAssociationsCommandService commands;

    private final KidAdapter adapter;

    @Operation(summary = "List a parent's kids",
               description = "Returns a page of the kids linked to one parent, for an admin or that parent.")
    @SecurityRequirement(name = "oauth2", scopes = { "parents.read", "kids.read" })
    @GetMapping("/parents/{parentId}/kids")
    ResponseEntity<PagedModel<KidModel>> findByParent(
            final @PathVariable UUID parentId,
            final Pageable pageable
    ) {
        log.debug("Listing kids for parent {}, page {}", parentId, pageable);
        return ResponseEntities.okOrNotFound(
                this.queries.findByParent(parentId, pageable).map(this.adapter::toPagedModel));
    }

    @Operation(summary = "Link a kid to a parent",
               description = "Hands the kid over to the parent. Only an admin gives a kid another parent: a " +
                             "parent may only repeat the link with a kid of their own, which changes nothing.")
    @ApiResponse(responseCode = "409", description = "A resource with the same unique values already exists")
    @SecurityRequirement(name = "oauth2", scopes = "parents.update")
    @PutMapping("/parents/{id}/kids/{kidId}")
    ResponseEntity<Void> bindParent(final @PathVariable UUID id, final @PathVariable UUID kidId) {
        log.debug("Linking kid {} to parent {}", kidId, id);
        return ResponseEntities.noContentOrNotFound(this.commands.bindParent(id, kidId));
    }

    @Operation(summary = "Enroll a kid in a classroom",
               description = "Enrolls the kid in the classroom, for an admin, its tutor or the school's " +
                             "director. Moving a kid also takes those rights over their current " +
                             "classroom.")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.update")
    @PutMapping("/classrooms/{id}/kids/{kidId}")
    ResponseEntity<Void> enroll(final @PathVariable UUID id, final @PathVariable UUID kidId) {
        log.debug("Enrolling kid {} in classroom {}", kidId, id);
        return ResponseEntities.noContentOrNotFound(this.commands.enroll(id, kidId));
    }

    @Operation(summary = "Take a kid out of a classroom",
               description = "Leaves the kid enrolled in no classroom, for an admin, its tutor or the " +
                             "school's director.")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.update")
    @DeleteMapping("/classrooms/{id}/kids/{kidId}")
    ResponseEntity<Void> unenroll(final @PathVariable UUID id, final @PathVariable UUID kidId) {
        log.debug("Taking kid {} out of classroom {}", kidId, id);
        return ResponseEntities.noContentOrNotFound(this.commands.unenroll(id, kidId));
    }

    @Operation(summary = "List a classroom's kids",
               description = "Returns a page of the kids enrolled in one of a school's classrooms, for an admin, the " +
                             "school's director, or the classroom's tutor and teaching staff.")
    @SecurityRequirement(name = "oauth2", scopes = { "classrooms.read", "kids.read" })
    @GetMapping("/schools/{schoolId}/classrooms/{classroomId}/kids")
    ResponseEntity<PagedModel<KidModel>> findByClassroom(
            final @PathVariable UUID schoolId,
            final @PathVariable UUID classroomId,
            final Pageable pageable
    ) {
        log.debug("Listing kids for classroom {} of school {}, page {}", classroomId, schoolId, pageable);
        return ResponseEntities.okOrNotFound(
                this.queries.findByClassroom(schoolId, classroomId, pageable).map(this.adapter::toPagedModel));
    }

}
