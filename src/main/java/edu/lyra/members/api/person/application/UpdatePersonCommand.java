package edu.lyra.members.api.person.application;

/**
 * Changes to a person's identity; a {@code null} component is left as it is.
 *
 * @param name the new given name
 * @param surname the new family name
 * @param mail the new e-mail address
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record UpdatePersonCommand(
        String name,
        String surname,
        String mail
) {}
