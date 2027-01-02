package edu.lyra.members.api.adult.application;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

/**
 * An adult as the application layer exposes it.
 *
 * @param id the adult's id
 * @param name the given name
 * @param surname the family name
 * @param mail the e-mail address; {@code null} if the caller may not see it
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record AdultView(
        UUID id,
        String name,
        String surname,
        @Nullable String mail
) {

    AdultView withoutMail() {
        return new AdultView(this.id, this.name, this.surname, null);
    }

}
