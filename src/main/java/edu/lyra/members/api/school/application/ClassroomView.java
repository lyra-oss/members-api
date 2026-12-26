package edu.lyra.members.api.school.application;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

/**
 * A classroom as the application layer exposes it.
 *
 * @param id the classroom's id
 * @param course the course number
 * @param group the group letter
 * @param tutorId the tutor's id, or {@code null}
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record ClassroomView(
        UUID id,
        int course,
        String group,
        @Nullable UUID tutorId
) {}
