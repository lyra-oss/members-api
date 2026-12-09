package edu.lyra.members.api.adult.application;

import java.util.UUID;

/**
 * An adult as the application layer exposes it.
 *
 * @param id the adult's id
 * @param name the given name
 * @param surname the family name
 * @param mail the e-mail address
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record AdultView(
        UUID id,
        String name,
        String surname,
        String mail
) {}
