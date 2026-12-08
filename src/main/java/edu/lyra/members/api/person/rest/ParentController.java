package edu.lyra.members.api.person.rest;

import java.net.URI;
import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.person.application.ParentService;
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
@RequestMapping("/parents")
class ParentController {

    private final ParentService service;
    private final ParentAdapter adapter;

    @Operation(summary = "List parents",
               description = "Returns a page of parents.")
    @SecurityRequirement(name = "oauth2", scopes = "parents.read")
    @GetMapping
    PagedModel<ParentModel> findAll(final Pageable pageable) {
        log.debug("Listing parents, page {}", pageable);
        return this.adapter.toPagedModel(this.service.findAll(pageable));
    }

    @Operation(summary = "Get a parent",
               description = "Returns one parent by id.")
    @SecurityRequirement(name = "oauth2", scopes = "parents.read")
    @GetMapping("/{id}")
    ResponseEntity<ParentModel> get(final @PathVariable UUID id) {
        log.debug("Fetching parent {}", id);
        return ResponseEntities.okOrNotFound(this.service.findById(id).map(this.adapter::toModel));
    }

    @Operation(summary = "Register a parent",
               description = "Registers a parent and returns it, with its URI in the Location header.")
    @ApiResponse(responseCode = "409", description = "A resource with the same unique values already exists")
    @SecurityRequirement(name = "oauth2", scopes = "parents.create")
    @PostMapping
    ResponseEntity<ParentModel> create(final @Valid @RequestBody ParentRequest request) {
        log.debug("Registering a parent");
        final ParentModel model    = this.adapter.toModel(this.service.register(this.adapter.toCommand(request)));
        final URI         location = model.getRequiredLink(IanaLinkRelations.SELF).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @Operation(summary = "Update a parent",
               description = "Partially updates a parent; fields left out are unchanged.")
    @ApiResponse(responseCode = "409", description = "A resource with the same unique values already exists")
    @SecurityRequirement(name = "oauth2", scopes = "parents.update")
    @PatchMapping("/{id}")
    ResponseEntity<Void> update(final @PathVariable UUID id, final @Valid @RequestBody ParentPatchRequest request) {
        log.debug("Updating parent {}", id);
        final boolean updated = this.service.update(id, this.adapter.toCommand(request)).isPresent();
        return ResponseEntities.noContentOrNotFound(updated);
    }

    @Operation(summary = "Delete a parent",
               description = "Deletes a parent. Fails while they still have kids linked.")
    @ApiResponse(responseCode = "409", description = "The parent still has kids linked")
    @SecurityRequirement(name = "oauth2", scopes = "parents.delete")
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(final @PathVariable UUID id) {
        log.debug("Deleting parent {}", id);
        return ResponseEntities.noContentOrNotFound(this.service.delete(id));
    }

    @Operation(summary = "Link a kid to a parent",
               description = "Makes the parent responsible for the kid.")
    @SecurityRequirement(name = "oauth2", scopes = "parents.update")
    @PutMapping("/{id}/kids/{kidId}")
    ResponseEntity<Void> bindKid(final @PathVariable UUID id, final @PathVariable UUID kidId) {
        log.debug("Binding kid {} to parent {}", kidId, id);
        return ResponseEntities.noContentOrNotFound(this.service.bindKid(id, kidId));
    }

}
