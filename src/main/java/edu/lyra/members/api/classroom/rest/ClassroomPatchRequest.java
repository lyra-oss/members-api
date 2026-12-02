package edu.lyra.members.api.classroom.rest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

record ClassroomPatchRequest(
        @Schema(description = "New course number, from 1 to 6; omit to keep it", example = "3")
        @Positive @Max(6) Integer course,
        @Schema(description = "New group letter, A to Z; omit to keep it", example = "B")
        @Pattern(regexp = "^[A-Z]$") String group
) {}
