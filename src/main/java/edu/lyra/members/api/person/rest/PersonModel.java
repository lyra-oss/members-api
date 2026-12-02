package edu.lyra.members.api.person.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ApiExamples;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

@Getter
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Relation(collectionRelation = "persons", itemRelation = "person")
class PersonModel
        extends RepresentationModel<PersonModel> {

    @Schema(description = "Id of the person", example = ApiExamples.PARENT_ID)
    private final UUID id;

    @Schema(description = "Given name", example = "Maria")
    private final String name;

    @Schema(description = "Family name", example = "Garcia")
    private final String surname;

    @Schema(description = "Email address", example = "maria.garcia@example.com")
    private final String mail;

}
