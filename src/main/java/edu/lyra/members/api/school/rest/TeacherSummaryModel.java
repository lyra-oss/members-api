package edu.lyra.members.api.school.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ApiExamples;
import io.swagger.v3.oas.annotations.extensions.Extension;
import io.swagger.v3.oas.annotations.extensions.ExtensionProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

@Getter
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Relation(collectionRelation = "teachers", itemRelation = "teacher")
@Schema(extensions = @Extension(properties = @ExtensionProperty(name = "x-collection-rel", value = "teachers")))
class TeacherSummaryModel
        extends RepresentationModel<TeacherSummaryModel> {

    @Schema(description = "Id of the teacher", example = ApiExamples.TEACHER_ID)
    private final UUID id;

    @Schema(description = "Given name", example = "Lucia")
    private final String name;

    @Schema(description = "Family name", example = "Fernandez")
    private final String surname;

    @Schema(description = "Email address, only for a teacher or an admin", example = "lucia.fernandez@example.com")
    private final @Nullable String mail;

}
