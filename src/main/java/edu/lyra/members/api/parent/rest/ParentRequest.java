package edu.lyra.members.api.parent.rest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record ParentRequest(
        @Schema(description = "Given name", example = "Maria")
        @NotBlank @Size(max = 100) String name,
        @Schema(description = "Family name", example = "Garcia")
        @NotBlank @Size(max = 100) String surname,
        @Schema(description = "Email address; unique across all persons", example = "maria.garcia@example.com")
        @Email @NotBlank @Size(max = 200) String mail
) {}
