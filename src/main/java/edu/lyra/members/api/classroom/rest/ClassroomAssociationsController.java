package edu.lyra.members.api.classroom.rest;

import java.util.UUID;

import edu.lyra.members.api.classroom.application.ClassroomService;
import edu.lyra.members.api.config.web.ResponseEntities;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
class ClassroomAssociationsController {

    private final ClassroomService service;
    private final ClassroomAdapter adapter;

    @Operation(summary = "Get a kid's classroom",
               description = "Returns the classroom the kid is enrolled in.")
    @SecurityRequirement(name = "oauth2", scopes = { "kids.read", "classrooms.read" })
    @GetMapping("/kids/{kidId}/classroom")
    ResponseEntity<ClassroomModel> findByKid(final @PathVariable UUID kidId) {
        log.debug("Fetching the classroom of kid {}", kidId);
        return ResponseEntities.okOrNotFound(this.service.findByKid(kidId).map(this.adapter::toModel));
    }

    @Operation(summary = "List a school's classrooms",
               description = "Returns a page of the classrooms of one school.")
    @SecurityRequirement(name = "oauth2", scopes = { "schools.read", "classrooms.read" })
    @GetMapping("/schools/{schoolId}/classrooms")
    ResponseEntity<PagedModel<ClassroomModel>> findBySchool(
            final @PathVariable UUID schoolId,
            final Pageable pageable
    ) {
        log.debug("Listing classrooms for school {}, page {}", schoolId, pageable);
        return ResponseEntities.okOrNotFound(
                this.service.findBySchool(schoolId, pageable).map(this.adapter::toPagedModel));
    }

}
