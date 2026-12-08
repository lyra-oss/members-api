package edu.lyra.members.api.school.rest;

import java.net.URI;
import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.school.application.SchoolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/schools")
class SchoolController {

    private final SchoolService service;
    private final SchoolAdapter adapter;

    @Operation(summary = "List schools",
               description = "Returns a page of schools.")
    @SecurityRequirement(name = "oauth2", scopes = "schools.read")
    @GetMapping
    PagedModel<SchoolModel> findAll(final Pageable pageable) {
        log.debug("Listing schools, page {}", pageable);
        return this.adapter.toPagedModel(this.service.findAll(pageable));
    }

    @Operation(summary = "Get a school",
               description = "Returns one school by id.")
    @SecurityRequirement(name = "oauth2", scopes = "schools.read")
    @GetMapping("/{id}")
    ResponseEntity<SchoolModel> get(final @PathVariable UUID id) {
        log.debug("Fetching school {}", id);
        return ResponseEntities.okOrNotFound(this.service.findById(id).map(this.adapter::toModel));
    }

    @Operation(summary = "Create a school",
               description = "Creates a school and returns it, with its URI in the Location header. Admin " +
                             "only.")
    @SecurityRequirement(name = "oauth2", scopes = { "schools.create", "role:admin" })
    @PostMapping
    ResponseEntity<SchoolModel> create(final @Valid @RequestBody SchoolRequest request) {
        log.debug("Creating a school");
        final SchoolModel model    = this.adapter.toModel(this.service.create(this.adapter.toCommand(request)));
        final URI         location = model.getRequiredLink(IanaLinkRelations.SELF).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @Operation(summary = "Update a school",
               description = "Updates the school's name. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = { "schools.update", "role:admin" })
    @PatchMapping("/{id}")
    ResponseEntity<Void> update(final @PathVariable UUID id, final @Valid @RequestBody SchoolRequest request) {
        log.debug("Updating school {}", id);
        final boolean updated = this.service.update(id, this.adapter.toCommand(request)).isPresent();
        return ResponseEntities.noContentOrNotFound(updated);
    }

    @Operation(summary = "Delete a school",
               description = "Deletes a school. Admin only. Fails while it still has classrooms or " +
                             "teachers.")
    @ApiResponse(responseCode = "409", description = "The school still has classrooms or teachers linked")
    @SecurityRequirement(name = "oauth2", scopes = { "schools.delete", "role:admin" })
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(final @PathVariable UUID id) {
        log.debug("Deleting school {}", id);
        return ResponseEntities.noContentOrNotFound(this.service.delete(id));
    }

    @Operation(summary = "Assign a teacher to a school",
               description = "Makes the school the teacher's workplace. A teacher can assign themself while without " +
                             "a school; an admin can also move them from another one.")
    @ApiResponse(responseCode = "409", description = "The teacher still has a classroom elsewhere")
    @SecurityRequirement(name = "oauth2", scopes = "teachers.update")
    @PutMapping("/{id}/teachers/{teacherId}")
    ResponseEntity<Void> assignTeacher(final @PathVariable UUID id, final @PathVariable UUID teacherId) {
        log.debug("Assigning teacher {} to school {}", teacherId, id);
        return ResponseEntities.noContentOrNotFound(this.service.assignTeacher(id, teacherId));
    }

    @Operation(summary = "Remove a teacher from a school",
               description = "Removes the teacher from the school's staff. Fails while they are still assigned to a " +
                             "classroom.")
    @ApiResponse(responseCode = "409", description = "The teacher directs the school or is in a classroom")
    @SecurityRequirement(name = "oauth2", scopes = "teachers.update")
    @DeleteMapping("/{id}/teachers/{teacherId}")
    ResponseEntity<Void> unassignTeacher(final @PathVariable UUID id, final @PathVariable UUID teacherId) {
        log.debug("Removing teacher {} from school {}", teacherId, id);
        return ResponseEntities.noContentOrNotFound(this.service.unassignTeacher(id, teacherId));
    }

    @Operation(summary = "Appoint a school's director",
               description = "Makes a member of the school's staff its director, replacing the previous " +
                             "one. Admin only.")
    @ApiResponse(responseCode = "422", description = "The teacher does not work at the school")
    @SecurityRequirement(name = "oauth2", scopes = { "schools.update", "role:admin" })
    @PutMapping("/{id}/director/{teacherId}")
    ResponseEntity<Void> appointDirector(final @PathVariable UUID id, final @PathVariable UUID teacherId) {
        log.debug("Appointing teacher {} director of school {}", teacherId, id);
        return ResponseEntities.noContentOrNotFound(this.service.appointDirector(id, teacherId));
    }

    @Operation(summary = "Remove a school's director",
               description = "Leaves the school without a director. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = { "schools.update", "role:admin" })
    @DeleteMapping("/{id}/director")
    ResponseEntity<Void> removeDirector(final @PathVariable UUID id) {
        log.debug("Removing the director of school {}", id);
        return ResponseEntities.noContentOrNotFound(this.service.removeDirector(id));
    }

}
