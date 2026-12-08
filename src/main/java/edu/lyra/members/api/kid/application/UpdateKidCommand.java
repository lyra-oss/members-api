package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Changes to a kid; a {@code null} component is left as it is.
 *
 * @param name the new given name
 * @param surname the new family name
 * @param birthdate the new date of birth
 * @param parent the new parent's id
 * @param classroom the new classroom's id
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record UpdateKidCommand(
        String name,
        String surname,
        LocalDate birthdate,
        UUID parent,
        UUID classroom
) {}
