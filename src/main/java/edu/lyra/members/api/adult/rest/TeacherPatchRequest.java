package edu.lyra.members.api.adult.rest;

import edu.lyra.members.api.config.validation.MailAddress;
import edu.lyra.members.api.config.validation.ReadableText;
import io.swagger.v3.oas.annotations.media.Schema;

record TeacherPatchRequest(
        @Schema(description = "New given name; omit to keep it", example = "Lucia")
        @ReadableText(max = 100) String name,
        @Schema(description = "New family name; omit to keep it", example = "Fernandez")
        @ReadableText(max = 100) String surname,
        @Schema(description = "New email address; omit to keep it", example = "lucia.fernandez@example.com")
        @MailAddress String mail
) {}
