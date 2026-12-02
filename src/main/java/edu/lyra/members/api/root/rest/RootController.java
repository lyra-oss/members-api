package edu.lyra.members.api.root.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.extern.slf4j.Slf4j;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Slf4j
@RestController
class RootController {

    private static final String[] COLLECTION_RELS =
            { "schools", "teachers", "parents", "kids", "classrooms", "persons" };

    @Operation(summary = "API entry point",
               description = "Returns links to every collection of the API.")
    @SecurityRequirement(name = "oauth2")
    @GetMapping("/")
    RootModel index() {
        log.debug("Building the root link index");
        final RootModel model = new RootModel();
        for(final String rel : COLLECTION_RELS) {
            model.add(this.link(rel));
        }
        return model;
    }

    private Link link(final String rel) {
        final String href = ServletUriComponentsBuilder.fromCurrentContextPath().path("/" + rel).toUriString();
        return Link.of(href, rel);
    }

    @Relation(collectionRelation = "roots", itemRelation = "root")
    static class RootModel
            extends RepresentationModel<RootModel> {

    }

}
