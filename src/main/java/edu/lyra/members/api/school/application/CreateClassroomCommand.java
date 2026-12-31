package edu.lyra.members.api.school.application;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.jspecify.annotations.Nullable;

/**
 * What a caller provides to create a classroom.
 *
 * @param course the course number
 * @param group the group letter
 * @param school the school's id
 * @param tutor the tutor's id, or {@code null}
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record CreateClassroomCommand(
        @Positive @Max(6) int course,
        @NotNull @Pattern(regexp = "^[A-Z]$") String group,
        @NotNull UUID school,
        @Nullable UUID tutor
) {}
