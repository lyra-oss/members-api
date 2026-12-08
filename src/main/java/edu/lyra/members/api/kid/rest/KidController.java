package edu.lyra.members.api.kid.rest;

import java.net.URI;
import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.kid.domain.Kid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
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

    private final KidAdapter                   adapter;
    private final PagedResourcesAssembler<Kid> pagedAssembler;

    @Operation(summary = "List kids",
               description = "Returns a page of the kids visible to the caller: all of them for an admin, their own " +
                             "children for a parent, the kids of the classrooms they teach or tutor for a teacher.")
    @SecurityRequirement(name = "oauth2", scopes = "kids.read")
    @GetMapping
    PagedModel<KidModel> findAll(final Pageable pageable) {
        log.debug("Listing kids visible to the authenticated principal, page {}", pageable);
        return this.adapter.findAll(pageable, this.pagedAssembler);
    }

    @Operation(summary = "Get a kid",
               description = "Returns one kid by id, if visible to the caller.")
    @SecurityRequirement(name = "oauth2", scopes = "kids.read")
    @GetMapping("/{id}")
    ResponseEntity<KidModel> get(final @PathVariable UUID id) {
        log.debug("Fetching kid {}", id);
        return ResponseEntities.okOrNotFound(this.adapter.findById(id));
    }

    @Operation(summary = "Register a kid",
               description = "Registers a kid and returns it, with its URI in the Location header. The caller must " +
                             "already be a registered parent.")
    @SecurityRequirement(name = "oauth2", scopes = "kids.create")
    @PostMapping
    ResponseEntity<KidModel> create(final @Valid @RequestBody KidRequest request) {
        log.debug("Registering a kid");
        final KidModel model    = this.adapter.create(request);
        final URI      location = model.getRequiredLink(IanaLinkRelations.SELF).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @Operation(summary = "Update a kid",
               description = "Partially updates a kid; fields left out are unchanged. Can also relink the kid to " +
                             "another parent or classroom.")
    @ApiResponse(responseCode = "409", description = "A resource with the same unique values already exists")
    @SecurityRequirement(name = "oauth2", scopes = "kids.update")
    @PatchMapping("/{id}")
    ResponseEntity<Void> update(final @PathVariable UUID id, final @Valid @RequestBody KidPatchRequest request) {
        log.debug("Updating kid {}", id);
        return ResponseEntities.noContentOrNotFound(this.adapter.update(id, request).isPresent());
    }

    @Operation(summary = "Delete a kid",
               description = "Deletes a kid.")
    @SecurityRequirement(name = "oauth2", scopes = "kids.delete")
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(final @PathVariable UUID id) {
        log.debug("Deleting kid {}", id);
        return ResponseEntities.noContentOrNotFound(this.adapter.delete(id));
    }

}
