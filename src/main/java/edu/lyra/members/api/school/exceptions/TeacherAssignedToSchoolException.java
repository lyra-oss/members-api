package edu.lyra.members.api.school.exceptions;

import edu.lyra.members.api.exceptions.ProblemException;
import edu.lyra.members.api.exceptions.ProblemKind;

/**
 * A teacher role is removed while its holder still works at a school.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class TeacherAssignedToSchoolException
        extends ProblemException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public TeacherAssignedToSchoolException(final String detail) {
        super(ProblemKind.CONFLICT, "teacher-assigned-to-school", "Teacher is still assigned to a school", detail);
    }

}
