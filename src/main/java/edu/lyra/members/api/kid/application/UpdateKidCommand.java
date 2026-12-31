package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.config.validation.ReadableText;
import org.jspecify.annotations.Nullable;

/**
 * Changes to a kid; a {@code null} component is left as it is.
 *
 * @param name the new given name
 * @param surname the new family name
 * @param birthdate the new date of birth
 * @param parent the new parent's id
 * @param classroom the new classroom's id
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record UpdateKidCommand(
        @ReadableText(max = 100) @Nullable String name,
        @ReadableText(max = 100) @Nullable String surname,
        @Nullable LocalDate birthdate,
        @Nullable UUID parent,
        @Nullable UUID classroom
) {

    /**
     * Tells whether the kid's own data would change, as opposed to only who or what they are linked to.
     *
     * @return {@code true} if a name or the date of birth is given
     */
    boolean editsDetails() {
        return this.name != null || this.surname != null || this.birthdate != null;
    }

}
