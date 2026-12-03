package edu.lyra.members.api.teacher.rest;

import java.util.UUID;

import edu.lyra.members.api.config.web.ApiExamples;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record TeacherRequest(
        @Schema(description = "Given name", example = "Lucia")
        @NotBlank @Size(max = 100) String name,
        @Schema(description = "Family name", example = "Fernandez")
        @NotBlank @Size(max = 100) String surname,
        @Schema(description = "Email address; unique across all persons", example = "lucia.fernandez@example.com")
        @Email @NotBlank @Size(max = 200) String mail,
        @Schema(description = "Id of the school the teacher belongs to",
                example = ApiExamples.SCHOOL_ID)
        @NotNull UUID school
) {}
