package edu.lyra.members.api.kid.rest;

import java.time.LocalDate;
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
@Schema(description = "A kid, linked to their `parent` and, once enrolled, to their `classroom`.")
@EqualsAndHashCode(callSuper = true)
@Relation(collectionRelation = "kids", itemRelation = "kid")
class KidModel
        extends RepresentationModel<KidModel> {

    @Schema(description = "Id of the kid", example = ApiExamples.KID_ID)
    private final UUID id;

    @Schema(description = "Given name", example = "Pablo")
    private final String name;

    @Schema(description = "Family name", example = "Garcia")
    private final String surname;

    @Schema(description = "Date of birth", example = "2019-04-12")
    private final LocalDate birthdate;

}
