package edu.lyra.members.api.adult.application;

import edu.lyra.members.api.config.validation.MailAddress;
import edu.lyra.members.api.config.validation.ReadableText;
import org.jspecify.annotations.Nullable;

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
        @ReadableText(max = 100) @Nullable String name,
        @ReadableText(max = 100) @Nullable String surname,
        @MailAddress @Nullable String mail
) {}
