package edu.lyra.members.api.school.rest;

import java.net.URI;
import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.school.application.SchoolCommandService;
import edu.lyra.members.api.school.application.SchoolQueryService;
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
@RequestMapping("/schools")
class SchoolController {

    private final SchoolQueryService   queries;
    private final SchoolCommandService commands;
    private final SchoolAdapter        adapter;

    @Operation(summary = "List schools",
               description = "Returns a page of schools.")
    @SecurityRequirement(name = "oauth2", scopes = "schools.read")
    @GetMapping
    PagedModel<SchoolModel> findAll(final Pageable pageable) {
        log.debug("Listing schools, page {}", pageable);
        return this.adapter.toPagedModel(this.queries.findAll(pageable));
    }

    @Operation(summary = "Get a school",
               description = "Returns one school by id.")
    @SecurityRequirement(name = "oauth2", scopes = "schools.read")
    @GetMapping("/{id}")
    ResponseEntity<SchoolModel> get(final @PathVariable UUID id) {
        log.debug("Fetching school {}", id);
        return ResponseEntities.okOrNotFound(this.queries.findById(id).map(this.adapter::toModel));
    }

    @Operation(summary = "Create a school",
               description = "Creates a school and returns it, with its URI in the Location header. Admin " +
                             "only.")
    @SecurityRequirement(name = "oauth2", scopes = "schools.create")
    @PostMapping
    ResponseEntity<SchoolModel> create(final @Valid @RequestBody SchoolRequest request) {
        log.debug("Creating a school");
        final SchoolModel model    = this.adapter.toModel(this.commands.create(this.adapter.toCommand(request)));
        final URI         location = model.getRequiredLink(IanaLinkRelations.SELF).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @Operation(summary = "Update a school",
               description = "Updates the school's name. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = "schools.update")
    @PatchMapping("/{id}")
    ResponseEntity<Void> update(final @PathVariable UUID id, final @Valid @RequestBody SchoolRequest request) {
        log.debug("Updating school {}", id);
        final boolean updated = this.commands.update(id, this.adapter.toCommand(request)).isPresent();
        return ResponseEntities.noContentOrNotFound(updated);
    }

    @Operation(summary = "Delete a school",
               description = "Deletes a school. Admin only. Fails while it still has classrooms or " +
                             "teachers.")
    @ApiResponse(responseCode = "409", description = "The school still has classrooms or teachers linked")
    @SecurityRequirement(name = "oauth2", scopes = "schools.delete")
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(final @PathVariable UUID id) {
        log.debug("Deleting school {}", id);
        return ResponseEntities.noContentOrNotFound(this.commands.delete(id));
    }

}
