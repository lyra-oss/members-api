package edu.lyra.members.api.person;

import java.util.UUID;

/**
 * What the person module tells other modules about a person.
 *
 * @param id the person's id
 * @param name the given name
 * @param surname the family name
 * @param mail the e-mail address
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record PersonSummary(
        UUID id,
        String name,
        String surname,
        String mail
) {}
