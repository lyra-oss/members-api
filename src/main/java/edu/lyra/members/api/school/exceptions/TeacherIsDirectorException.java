package edu.lyra.members.api.school.exceptions;

import edu.lyra.members.api.exceptions.ProblemException;
import edu.lyra.members.api.exceptions.ProblemKind;

/**
 * A teacher is taken off the staff of a school they still direct.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class TeacherIsDirectorException
        extends ProblemException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public TeacherIsDirectorException(final String detail) {
        super(ProblemKind.CONFLICT, "teacher-is-director", "Teacher directs the school", detail);
    }

}
