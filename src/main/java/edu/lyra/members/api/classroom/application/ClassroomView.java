package edu.lyra.members.api.classroom.application;

import java.util.UUID;

/**
 * A classroom as the application layer exposes it.
 *
 * @param id the classroom's id
 * @param course the course number
 * @param group the group letter
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record ClassroomView(
        UUID id,
        int course,
        String group
) {}
