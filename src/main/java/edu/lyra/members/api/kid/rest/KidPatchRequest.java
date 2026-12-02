package edu.lyra.members.api.kid.rest;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.config.web.ApiExamples;
import edu.lyra.members.api.config.web.NotBlankIfPresent;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

record KidPatchRequest(
        @Schema(description = "New given name; omit to keep it", example = "Pablo")
        @NotBlankIfPresent @Size(max = 100) String name,
        @Schema(description = "New family name; omit to keep it", example = "Garcia")
        @NotBlankIfPresent @Size(max = 100) String surname,
        @Schema(description = "New date of birth, in the past; omit to keep it", example = "2019-04-12")
        @Past LocalDate birthdate,
        @Schema(description = "Id of the parent to relink the kid to; omit to keep it",
                example = ApiExamples.PARENT_ID)
        UUID parent,
        @Schema(description = "Id of the classroom to enroll the kid in; omit to keep it",
                example = ApiExamples.CLASSROOM_ID)
        UUID classroom
) {}
