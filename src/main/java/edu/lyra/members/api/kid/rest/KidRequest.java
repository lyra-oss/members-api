package edu.lyra.members.api.kid.rest;

import java.time.LocalDate;

import edu.lyra.members.api.config.validation.ReadableText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record KidRequest(
        @Schema(description = "Given name", example = "Pablo")
        @NotNull @ReadableText(max = 100) String name,
        @Schema(description = "Family name", example = "Garcia")
        @NotNull @ReadableText(max = 100) String surname,
        @Schema(description = "Date of birth, in the past", example = "2019-04-12")
        @NotNull LocalDate birthdate
) {}
