package edu.lyra.members.api.adult.rest;

import java.util.UUID;

import edu.lyra.members.api.adult.application.AdultCommandService;
import edu.lyra.members.api.adult.application.AdultQueryService;
import edu.lyra.members.api.config.web.ResponseEntities;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/adults")
class AdultController {

    private final AdultQueryService   queries;
    private final AdultCommandService commands;
    private final AdultAdapter        adapter;

    @Operation(summary = "List adults",
               description = "Returns a page of every adult. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = "adults.read")
    @GetMapping
    PagedModel<AdultModel> findAll(final Pageable pageable) {
        log.debug("Listing adults, page {}", pageable);
        return this.adapter.toPagedModel(this.queries.findAll(pageable));
    }

    @Operation(summary = "Get an adult",
               description = "Returns one adult by id. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = "adults.read")
    @GetMapping("/{id}")
    ResponseEntity<AdultModel> get(final @PathVariable UUID id) {
        log.debug("Fetching adult {}", id);
        return ResponseEntities.okOrNotFound(this.queries.findById(id).map(this.adapter::toModel));
    }

    @Operation(summary = "Grant the parent role",
               description = "Makes the adult a parent, also after an admin removed that role. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = "adults.update")
    @PutMapping("/{id}/parent")
    ResponseEntity<Void> grantParentRole(final @PathVariable UUID id) {
        log.debug("Granting the parent role to adult {}", id);
        return ResponseEntities.noContentOrNotFound(this.commands.grantParentRole(id));
    }

    @Operation(summary = "Grant the teacher role",
               description = "Makes the adult a teacher, eligible to be assigned to a school, also after an admin " +
                             "removed that role. Admin only.")
    @SecurityRequirement(name = "oauth2", scopes = "adults.update")
    @PutMapping("/{id}/teacher")
    ResponseEntity<Void> grantTeacherRole(final @PathVariable UUID id) {
        log.debug("Granting the teacher role to adult {}", id);
        return ResponseEntities.noContentOrNotFound(this.commands.grantTeacherRole(id));
    }

    @Operation(summary = "Revoke the parent role",
               description = "Removes the adult's parent role, which they cannot take back by registering. Admin " +
                             "only. Fails while they still have kids linked.")
    @ApiResponse(responseCode = "409", description = "The adult still has kids linked")
    @SecurityRequirement(name = "oauth2", scopes = "adults.update")
    @DeleteMapping("/{id}/parent")
    ResponseEntity<Void> revokeParentRole(final @PathVariable UUID id) {
        log.debug("Revoking the parent role from adult {}", id);
        return ResponseEntities.noContentOrNotFound(this.commands.revokeParentRole(id));
    }

    @Operation(summary = "Revoke the teacher role",
               description = "Removes the adult's teacher role, which they cannot take back by registering. Admin " +
                             "only. Fails while they are still assigned to a classroom or a school.")
    @ApiResponse(responseCode = "409", description = "The adult is still assigned to a classroom or a school")
    @SecurityRequirement(name = "oauth2", scopes = "adults.update")
    @DeleteMapping("/{id}/teacher")
    ResponseEntity<Void> revokeTeacherRole(final @PathVariable UUID id) {
        log.debug("Revoking the teacher role from adult {}", id);
        return ResponseEntities.noContentOrNotFound(this.commands.revokeTeacherRole(id));
    }

}
