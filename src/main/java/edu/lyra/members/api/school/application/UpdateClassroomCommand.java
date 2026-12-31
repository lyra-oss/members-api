package edu.lyra.members.api.school.application;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.jspecify.annotations.Nullable;

/**
 * Changes to a classroom; a {@code null} component is left as it is.
 *
 * @param course the new course number
 * @param group the new group letter
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record UpdateClassroomCommand(
        @Positive @Max(6) @Nullable Integer course,
        @Pattern(regexp = "^[A-Z]$") @Nullable String group
) {}
