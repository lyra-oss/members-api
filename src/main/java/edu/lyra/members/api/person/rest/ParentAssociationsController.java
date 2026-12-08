package edu.lyra.members.api.person.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ResponseEntities;
import edu.lyra.members.api.person.application.ParentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
class ParentAssociationsController {

    private final ParentService service;
    private final ParentAdapter adapter;

    @Operation(summary = "Get a kid's parent",
               description = "Returns the parent the kid is linked to.")
    @SecurityRequirement(name = "oauth2", scopes = { "kids.read", "parents.read" })
    @GetMapping("/kids/{kidId}/parent")
    ResponseEntity<ParentModel> findByKid(final @PathVariable UUID kidId) {
        log.debug("Fetching the parent of kid {}", kidId);
        return ResponseEntities.okOrNotFound(this.service.findByKid(kidId).map(this.adapter::toModel));
    }

}
