package edu.lyra.members.api.kid.application;

import java.time.LocalDate;

/**
 * What a parent provides to register a kid.
 *
 * @param name the given name
 * @param surname the family name
 * @param birthdate the date of birth
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record CreateKidCommand(
        String name,
        String surname,
        LocalDate birthdate
) {}
