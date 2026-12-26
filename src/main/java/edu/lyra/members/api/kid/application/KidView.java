package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

/**
 * A kid as the application layer exposes it.
 *
 * @param id the kid's id
 * @param name the given name
 * @param surname the family name
 * @param birthdate the date of birth
 * @param parentId the parent's id
 * @param classroomId the classroom's id, or {@code null}
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record KidView(
        UUID id,
        String name,
        String surname,
        LocalDate birthdate,
        UUID parentId,
        @Nullable UUID classroomId
) {}
