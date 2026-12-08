package edu.lyra.members.api.school.application;

/**
 * Changes to a classroom; a {@code null} component is left as it is.
 *
 * @param course the new course number
 * @param group the new group letter
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record UpdateClassroomCommand(
        Integer course,
        String group
) {}
