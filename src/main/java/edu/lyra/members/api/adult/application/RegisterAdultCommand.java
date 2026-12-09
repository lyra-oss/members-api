package edu.lyra.members.api.adult.application;

/**
 * What someone provides to register as a parent or a teacher.
 *
 * @param name the given name
 * @param surname the family name
 * @param mail the e-mail address
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record RegisterAdultCommand(
        String name,
        String surname,
        String mail
) {}
