package edu.lyra.members.api.adult.application;

import edu.lyra.members.api.config.validation.MailAddress;
import edu.lyra.members.api.config.validation.ReadableText;
import jakarta.validation.constraints.NotNull;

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
        @NotNull @ReadableText(max = 100) String name,
        @NotNull @ReadableText(max = 100) String surname,
        @NotNull @MailAddress String mail
) {}
