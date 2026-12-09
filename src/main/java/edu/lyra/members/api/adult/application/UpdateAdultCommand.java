package edu.lyra.members.api.adult.application;

/**
 * Changes to an adult's identity; a {@code null} component is left as it is.
 *
 * @param name the new given name
 * @param surname the new family name
 * @param mail the new e-mail address
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record UpdateAdultCommand(
        String name,
        String surname,
        String mail
) {}
