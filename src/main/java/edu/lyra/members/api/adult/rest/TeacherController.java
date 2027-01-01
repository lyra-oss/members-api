package edu.lyra.members.api.adult.rest;

import java.net.URI;
import java.util.UUID;

import edu.lyra.members.api.adult.application.TeacherCommandService;
import edu.lyra.members.api.adult.application.TeacherQueryService;
import edu.lyra.members.api.config.web.ResponseEntities;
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
@RequestMapping("/teachers")
class TeacherController {

    private final TeacherQueryService   queries;
    private final TeacherCommandService commands;
    private final TeacherAdapter        adapter;

    @Operation(summary = "List teachers",
               description = "Returns a page of teachers. Only a teacher or an admin gets their e-mail addresses " +
                             "and may sort by mail: for anyone else, sort=mail is a 400.")
    @SecurityRequirement(name = "oauth2", scopes = "teachers.read")
    @GetMapping
    PagedModel<TeacherModel> findAll(final Pageable pageable) {
        log.debug("Listing teachers, page {}", pageable);
        return this.adapter.toPagedModel(this.queries.findAll(pageable));
    }

    @Operation(summary = "Get a teacher",
               description = "Returns one teacher by id. Only a teacher or an admin gets the e-mail address.")
    @SecurityRequirement(name = "oauth2", scopes = "teachers.read")
    @GetMapping("/{id}")
    ResponseEntity<TeacherModel> get(final @PathVariable UUID id) {
        log.debug("Fetching teacher {}", id);
        return ResponseEntities.okOrNotFound(this.queries.findById(id).map(this.adapter::toModel));
    }

    @Operation(summary = "Register a teacher",
               description = "Registers the caller as a teacher and returns it, with its URI in the Location " +
                             "header. Forbidden to someone whose teacher role an admin removed: only an admin " +
                             "gives it back.")
    @ApiResponse(responseCode = "409", description = "Already registered, or the e-mail address is taken")
    @SecurityRequirement(name = "oauth2", scopes = "teachers.create")
    @PostMapping
    ResponseEntity<TeacherModel> create(final @Valid @RequestBody TeacherRequest request) {
        log.debug("Registering a teacher");
        final TeacherModel model    = this.adapter.toModel(this.commands.register(this.adapter.toCommand(request)));
        final URI          location = model.getRequiredLink(IanaLinkRelations.SELF).toUri();
        return ResponseEntity.created(location).body(model);
    }

    @Operation(summary = "Update a teacher",
               description = "Partially updates a teacher; fields left out are unchanged.")
    @ApiResponse(responseCode = "409", description = "A resource with the same unique values already exists")
    @SecurityRequirement(name = "oauth2", scopes = "teachers.update")
    @PatchMapping("/{id}")
    ResponseEntity<Void> update(final @PathVariable UUID id, final @Valid @RequestBody TeacherPatchRequest request) {
        log.debug("Updating teacher {}", id);
        final boolean updated = this.commands.update(id, this.adapter.toCommand(request)).isPresent();
        return ResponseEntities.noContentOrNotFound(updated);
    }

    @Operation(summary = "Delete a teacher",
               description = "Removes the teacher role; the adult is kept. If an admin does it, only an admin " +
                             "gives the role back. Fails while they are still assigned to a classroom or a school.")
    @ApiResponse(responseCode = "409", description = "The teacher is still assigned to a classroom or a school")
    @SecurityRequirement(name = "oauth2", scopes = "teachers.delete")
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(final @PathVariable UUID id) {
        log.debug("Deleting teacher {}", id);
        return ResponseEntities.noContentOrNotFound(this.commands.delete(id));
    }

}
