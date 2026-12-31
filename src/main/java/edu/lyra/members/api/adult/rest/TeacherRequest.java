package edu.lyra.members.api.adult.rest;

import edu.lyra.members.api.config.validation.MailAddress;
import edu.lyra.members.api.config.validation.ReadableText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record TeacherRequest(
        @Schema(description = "Given name", example = "Lucia")
        @NotNull @ReadableText(max = 100) String name,
        @Schema(description = "Family name", example = "Fernandez")
        @NotNull @ReadableText(max = 100) String surname,
        @Schema(description = "Email address; unique across all adults", example = "lucia.fernandez@example.com")
        @NotNull @MailAddress String mail
) {}
