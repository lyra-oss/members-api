package edu.lyra.members.api.school.exceptions;

import edu.lyra.members.api.exceptions.ProblemException;
import edu.lyra.members.api.exceptions.ProblemKind;

/**
 * A teacher is removed while still tutoring or teaching a classroom.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class TeacherAssignedToClassroomException
        extends ProblemException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public TeacherAssignedToClassroomException(final String detail) {
        super(ProblemKind.CONFLICT, "teacher-assigned-to-classroom",
                "Teacher is still assigned to a classroom", detail);
    }

}
