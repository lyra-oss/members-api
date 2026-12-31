package edu.lyra.members.api.kid.application;

import java.time.LocalDate;

import edu.lyra.members.api.config.validation.ReadableText;
import jakarta.validation.constraints.NotNull;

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
        @NotNull @ReadableText(max = 100) String name,
        @NotNull @ReadableText(max = 100) String surname,
        @NotNull LocalDate birthdate
) {}
