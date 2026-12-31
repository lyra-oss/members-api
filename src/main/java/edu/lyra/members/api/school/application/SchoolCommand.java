package edu.lyra.members.api.school.application;

import edu.lyra.members.api.config.validation.ReadableText;
import jakarta.validation.constraints.NotNull;

/**
 * What a caller provides to create or rename a school.
 *
 * @param name the school's name
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record SchoolCommand(
        @NotNull @ReadableText(max = 100) String name
) {}
