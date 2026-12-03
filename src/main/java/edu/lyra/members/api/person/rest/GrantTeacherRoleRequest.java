package edu.lyra.members.api.person.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ApiExamples;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record GrantTeacherRoleRequest(
        @Schema(description = "Id of the school the new teacher belongs to",
                example = ApiExamples.SCHOOL_ID)
        @NotNull UUID school
) {}
