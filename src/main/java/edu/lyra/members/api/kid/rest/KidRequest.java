package edu.lyra.members.api.kid.rest;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

record KidRequest(
        @Schema(description = "Given name", example = "Pablo")
        @NotBlank @Size(max = 100) String name,
        @Schema(description = "Family name", example = "Garcia")
        @NotBlank @Size(max = 100) String surname,
        @Schema(description = "Date of birth, in the past", example = "2019-04-12")
        @Past @NotNull LocalDate birthdate
) {}
