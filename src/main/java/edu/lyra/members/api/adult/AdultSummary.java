package edu.lyra.members.api.adult;

import java.util.UUID;

/**
 * What the adult module tells other modules about an adult.
 *
 * @param id the adult's id
 * @param name the given name
 * @param surname the family name
 * @param mail the e-mail address
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record AdultSummary(
        UUID id,
        String name,
        String surname,
        String mail
) {}
