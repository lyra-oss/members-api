package edu.lyra.members.api.kid.rest;

import java.net.URI;
import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.kid.application.KidCommandService;
import edu.lyra.members.api.kid.application.KidQueryService;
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
@RequestMapping("/kids")
class KidController {

    private final KidQueryService   queries;
    private final KidCommandService commands;
    private final KidAdapter        adapter;

    @Operation(summary = "List kids",
               description = "Returns a page of the caller's own children, or of every kid for an admin.")
    @SecurityRequirement(name = "oauth2", scopes = "kids.read")
    @GetMapping
    PagedModel<KidModel> findAll(final Pageable pageable) {
        log.debug("Listing the caller's kids, page {}", pageable);
        return this.adapter.toPagedModel(this.queries.findAll(pageable));
    }

    @Operation(summary = "Get a kid",
               description = "Returns one kid by id, for an admin, their parent, or whoever teaches, tutors or " +
                             "directs their classroom.")
    @SecurityRequirement(name = "oauth2", scopes = "kids.read")
    @GetMapping("/{id}")
    ResponseEntity<KidModel> get(final @PathVariable UUID id) {
        log.debug("Fetching kid {}", id);
        return ResponseEntities.okOrNotFound(this.queries.findById(id).map(this.adapter::toModel));
    }

    @Operation(summary = "Register a kid",
               description = "Registers a kid of the caller, who must be a parent, and returns it, with its URI in " +
                             "the Location header.")
    @ApiResponse(responseCode = "409", description = "A resource with the same unique values already exists")
    @ApiResponse(responseCode = "422", description = "The date of birth is not in the past")
    @SecurityRequirement(name = "oauth2", scopes = "kids.create")
    @PostMapping
    ResponseEntity<KidModel> create(final @Valid @RequestBody KidRequest request) {
        log.debug("Registering a kid");
        final KidModel model    = this.adapter.toModel(this.commands.create(this.adapter.toCommand(request)));
        final URI      location = model.getRequiredLink(IanaLinkRelations.SELF).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @Operation(summary = "Update a kid",
               description = "Partially updates a kid, for an admin, their parent or their classroom's tutor; fields " +
                             "left out are unchanged. Only an admin gives the kid another parent, and another " +
                             "classroom takes the rights of an enrollment.")
    @ApiResponse(responseCode = "409", description = "A resource with the same unique values already exists")
    @ApiResponse(responseCode = "422", description = "The new parent or classroom does not exist, or the " +
                                                  "date of birth is not in the past")
    @SecurityRequirement(name = "oauth2", scopes = "kids.update")
    @PatchMapping("/{id}")
    ResponseEntity<Void> update(final @PathVariable UUID id, final @Valid @RequestBody KidPatchRequest request) {
        log.debug("Updating kid {}", id);
        final boolean updated = this.commands.update(id, this.adapter.toCommand(request)).isPresent();
        return ResponseEntities.noContentOrNotFound(updated);
    }

    @Operation(summary = "Delete a kid",
               description = "Deletes a kid, for an admin or their parent.")
    @SecurityRequirement(name = "oauth2", scopes = "kids.delete")
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(final @PathVariable UUID id) {
        log.debug("Deleting kid {}", id);
        return ResponseEntities.noContentOrNotFound(this.commands.delete(id));
    }

}
