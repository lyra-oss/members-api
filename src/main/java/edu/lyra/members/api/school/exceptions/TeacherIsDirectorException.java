package edu.lyra.members.api.school.exceptions;

import edu.lyra.members.api.exceptions.ConflictException;

/**
 * A teacher is taken off the staff of a school they still direct.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class TeacherIsDirectorException
        extends ConflictException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public TeacherIsDirectorException(final String detail) {
        super("teacher-is-director", "Teacher directs the school", detail);
    }

}
