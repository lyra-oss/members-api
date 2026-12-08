package edu.lyra.members.api.person.application;

/**
 * What someone provides to register as a parent or a teacher.
 *
 * @param name the given name
 * @param surname the family name
 * @param mail the e-mail address
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record RegisterPersonCommand(
        String name,
        String surname,
        String mail
) {}
