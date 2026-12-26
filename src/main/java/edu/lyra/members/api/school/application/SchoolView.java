package edu.lyra.members.api.school.application;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

/**
 * A school as the application layer exposes it.
 *
 * @param id the school's id
 * @param name the school's name
 * @param directorId the director's id, or {@code null}
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record SchoolView(
        UUID id,
        String name,
        @Nullable UUID directorId
) {}
