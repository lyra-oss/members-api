package edu.lyra.members.api.school.application;

import java.util.UUID;

/**
 * A school as the application layer exposes it.
 *
 * @param id the school's id
 * @param name the school's name
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record SchoolView(
        UUID id,
        String name
) {}
