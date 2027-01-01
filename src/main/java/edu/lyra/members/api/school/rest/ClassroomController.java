package edu.lyra.members.api.school.rest;

import java.net.URI;
import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.school.application.ClassroomCommandService;
import edu.lyra.members.api.school.application.ClassroomQueryService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/classrooms")
class ClassroomController {

    private final ClassroomQueryService   queries;
    private final ClassroomCommandService commands;
    private final ClassroomAdapter        adapter;

    @Operation(summary = "List classrooms",
               description = "Returns a page of classrooms.")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.read")
    @GetMapping
    PagedModel<ClassroomModel> findAll(final Pageable pageable) {
        log.debug("Listing classrooms, page {}", pageable);
        return this.adapter.toPagedModel(this.queries.findAll(pageable));
    }

    @Operation(summary = "Get a classroom",
               description = "Returns one classroom by id.")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.read")
    @GetMapping("/{id}")
    ResponseEntity<ClassroomModel> get(final @PathVariable UUID id) {
        log.debug("Fetching classroom {}", id);
        return ResponseEntities.okOrNotFound(this.queries.findById(id).map(this.adapter::toModel));
    }

    @Operation(summary = "Create a classroom",
               description = "Creates a classroom in a school, optionally with a tutor from that same school, and " +
                             "returns it with its URI in the Location header. For an admin or the school's " +
                             "director.")
    @ApiResponse(responseCode = "409", description = "A resource with the same unique values already exists")
    @ApiResponse(responseCode = "422", description = "The school or the tutor does not exist, or the tutor does " +
                                                         "not belong to the school")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.create")
    @PostMapping
    ResponseEntity<ClassroomModel> create(final @Valid @RequestBody ClassroomRequest request) {
        log.debug("Creating a classroom");
        final ClassroomModel model    = this.adapter.toModel(this.commands.create(this.adapter.toCommand(request)));
        final URI            location = model.getRequiredLink(IanaLinkRelations.SELF).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @Operation(summary = "Update a classroom",
               description = "Partially updates a classroom's course and group, for an admin, its tutor or the " +
                             "school's director.")
    @ApiResponse(responseCode = "409", description = "A resource with the same unique values already exists")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.update")
    @PatchMapping("/{id}")
    ResponseEntity<Void> update(final @PathVariable UUID id, final @Valid @RequestBody ClassroomPatchRequest request) {
        log.debug("Updating classroom {}", id);
        final boolean updated = this.commands.update(id, this.adapter.toCommand(request)).isPresent();
        return ResponseEntities.noContentOrNotFound(updated);
    }

    @Operation(summary = "Delete a classroom",
               description = "Deletes a classroom, for an admin or the school's director. Fails while kids " +
                             "are still enrolled.")
    @ApiResponse(responseCode = "409", description = "The classroom still has kids enrolled")
    @SecurityRequirement(name = "oauth2", scopes = "classrooms.delete")
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(final @PathVariable UUID id) {
        log.debug("Deleting classroom {}", id);
        return ResponseEntities.noContentOrNotFound(this.commands.delete(id));
    }

}
