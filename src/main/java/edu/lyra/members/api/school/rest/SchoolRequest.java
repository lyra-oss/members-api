package edu.lyra.members.api.school.rest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record SchoolRequest(
        @Schema(description = "Name of the school", example = "Lyra International School")
        @NotBlank @Size(max = 100) String name
) {}
