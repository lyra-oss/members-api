package edu.lyra.members.api.classroom.application;

import java.util.UUID;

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
        int course,
        String group,
        UUID school,
        UUID tutor
) {}
