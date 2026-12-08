package edu.lyra.members.api.school.application;

/**
 * What a caller provides to create or rename a school.
 *
 * @param name the school's name
 *
 * @author Esteban Cristóbal Rodríguez
 */
public record SchoolCommand(
        String name
) {}
