package edu.lyra.members.api.person.application;

import java.util.UUID;

/**
 * A person as the application layer exposes it.
 *
 * @param id the person's id
 * @param name the given name
 * @param surname the family name
 * @param mail the e-mail address
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record PersonView(
        UUID id,
        String name,
        String surname,
        String mail
) {}
