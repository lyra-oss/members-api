package edu.lyra.members.api.adult.rest;

import edu.lyra.members.api.config.validation.MailAddress;
import edu.lyra.members.api.config.validation.ReadableText;
import io.swagger.v3.oas.annotations.media.Schema;

record ParentPatchRequest(
        @Schema(description = "New given name; omit to keep it", example = "Maria")
        @ReadableText(max = 100) String name,
        @Schema(description = "New family name; omit to keep it", example = "Garcia")
        @ReadableText(max = 100) String surname,
        @Schema(description = "New email address; omit to keep it", example = "maria.garcia@example.com")
        @MailAddress String mail
) {}
