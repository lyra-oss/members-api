package edu.lyra.members.api.school.application;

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
        @Nullable Integer course,
        @Nullable String group
) {}
