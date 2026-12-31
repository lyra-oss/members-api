package edu.lyra.members.api.school.rest;

import edu.lyra.members.api.config.validation.ReadableText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record SchoolRequest(
        @Schema(description = "Name of the school", example = "Lyra International School")
        @NotNull @ReadableText(max = 100) String name
) {}
