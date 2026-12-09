package edu.lyra.members.api.school.rest;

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
@Schema(description = "A school, linked to its `director` when it has one.")
@EqualsAndHashCode(callSuper = true)
@Relation(collectionRelation = "schools", itemRelation = "school")
class SchoolModel
        extends RepresentationModel<SchoolModel> {

    @Schema(description = "Id of the school", example = ApiExamples.SCHOOL_ID)
    private final UUID id;

    @Schema(description = "Name of the school", example = "Lyra International School")
    private final String name;

}
