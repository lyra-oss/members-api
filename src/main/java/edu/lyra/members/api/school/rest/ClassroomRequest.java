package edu.lyra.members.api.school.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ApiExamples;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

record ClassroomRequest(
        @Schema(description = "Course number, from 1 to 6", example = "3")
        @NotNull @Positive @Max(6) Integer course,
        @Schema(description = "Group letter, A to Z", example = "B")
        @NotNull @Pattern(regexp = "^[A-Z]$") String group,
        @Schema(description = "Id of the school the classroom belongs to",
                example = ApiExamples.SCHOOL_ID)
        @NotNull UUID school,
        @Schema(description = "Id of the tutor teacher, who must belong to the same school; optional",
                example = ApiExamples.TEACHER_ID)
        UUID tutor
) {}
