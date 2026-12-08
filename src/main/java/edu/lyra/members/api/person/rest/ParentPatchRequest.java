package edu.lyra.members.api.person.rest;

import edu.lyra.members.api.config.web.NotBlankIfPresent;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

record ParentPatchRequest(
        @Schema(description = "New given name; omit to keep it", example = "Maria")
        @NotBlankIfPresent @Size(max = 100) String name,
        @Schema(description = "New family name; omit to keep it", example = "Garcia")
        @NotBlankIfPresent @Size(max = 100) String surname,
        @Schema(description = "New email address; omit to keep it", example = "maria.garcia@example.com")
        @Email @NotBlankIfPresent @Size(max = 200) String mail
) {}
