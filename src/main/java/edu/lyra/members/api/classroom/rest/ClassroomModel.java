package edu.lyra.members.api.classroom.rest;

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
@Relation(collectionRelation = "classrooms", itemRelation = "classroom")
class ClassroomModel
        extends RepresentationModel<ClassroomModel> {

    @Schema(description = "Id of the classroom", example = ApiExamples.CLASSROOM_ID)
    private final UUID id;

    @Schema(description = "Course number", example = "3")
    private final int course;

    @Schema(description = "Group letter", example = "B")
    private final String group;

}
