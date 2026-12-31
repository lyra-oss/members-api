package edu.lyra.members.api.kid.rest;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.config.validation.ReadableText;
import edu.lyra.members.api.config.web.ApiExamples;
import io.swagger.v3.oas.annotations.media.Schema;

record KidPatchRequest(
        @Schema(description = "New given name; omit to keep it", example = "Pablo")
        @ReadableText(max = 100) String name,
        @Schema(description = "New family name; omit to keep it", example = "Garcia")
        @ReadableText(max = 100) String surname,
        @Schema(description = "New date of birth, in the past; omit to keep it", example = "2019-04-12")
        LocalDate birthdate,
        @Schema(description = "Id of the parent to relink the kid to; omit to keep it",
                example = ApiExamples.PARENT_ID)
        UUID parent,
        @Schema(description = "Id of the classroom to enroll the kid in; omit to keep it",
                example = ApiExamples.CLASSROOM_ID)
        UUID classroom
) {}
