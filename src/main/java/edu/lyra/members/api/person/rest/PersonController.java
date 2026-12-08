package edu.lyra.members.api.person.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.person.domain.Person;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/persons")
class PersonController {

    private final PersonAdapter adapter;
    private final PagedResourcesAssembler<Person> pagedAssembler;

    @Operation(summary = "List persons",
               description = "Returns a page of every person. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = { "persons.read", "role:admin" })
    @GetMapping
    PagedModel<PersonModel> findAll(final Pageable pageable) {
        log.debug("Listing persons, page {}", pageable);
        return this.adapter.findAll(pageable, this.pagedAssembler);
    }

    @Operation(summary = "Get a person",
               description = "Returns one person by id. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = { "persons.read", "role:admin" })
    @GetMapping("/{id}")
    ResponseEntity<PersonModel> get(final @PathVariable UUID id) {
        log.debug("Fetching person {}", id);
        return ResponseEntities.okOrNotFound(this.adapter.findById(id));
    }

    @Operation(summary = "Grant the parent role",
               description = "Makes the person a parent. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = { "parents.create", "role:admin" })
    @PutMapping("/{id}/parent")
    ResponseEntity<Void> grantParentRole(final @PathVariable UUID id) {
        log.debug("Granting the parent role to person {}", id);
        return ResponseEntities.noContentOrNotFound(this.adapter.grantParentRole(id));
    }

    @Operation(summary = "Grant the teacher role",
               description = "Makes the person a teacher at the given school. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = { "teachers.create", "role:admin" })
    @PutMapping("/{id}/teacher")
    ResponseEntity<Void> grantTeacherRole(
            final @PathVariable UUID id,
            final @Valid @RequestBody GrantTeacherRoleRequest request
    ) {
        log.debug("Granting the teacher role to person {}", id);
        return ResponseEntities.noContentOrNotFound(this.adapter.grantTeacherRole(id, request));
    }

    @Operation(summary = "Revoke the parent role",
               description = "Removes the person's parent role. Admin only. Fails while they still have kids linked.")
    @ApiResponse(responseCode = "409", description = "The person still has kids linked")
    @SecurityRequirement(name = "oauth2", scopes = { "parents.create", "role:admin" })
    @DeleteMapping("/{id}/parent")
    ResponseEntity<Void> revokeParentRole(final @PathVariable UUID id) {
        log.debug("Revoking the parent role from person {}", id);
        return ResponseEntities.noContentOrNotFound(this.adapter.revokeParentRole(id));
    }

    @Operation(summary = "Revoke the teacher role",
               description = "Removes the person's teacher role. Admin only. Fails while they are still assigned to " +
                             "a classroom.")
    @ApiResponse(responseCode = "409", description = "The person is still assigned to a classroom")
    @SecurityRequirement(name = "oauth2", scopes = { "teachers.create", "role:admin" })
    @DeleteMapping("/{id}/teacher")
    ResponseEntity<Void> revokeTeacherRole(final @PathVariable UUID id) {
        log.debug("Revoking the teacher role from person {}", id);
        return ResponseEntities.noContentOrNotFound(this.adapter.revokeTeacherRole(id));
    }

}
