package edu.lyra.members.api.school.exceptions;

import edu.lyra.members.api.exceptions.ConflictException;

/**
 * A teacher is removed while still tutoring or teaching a classroom.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class TeacherAssignedToClassroomException
        extends ConflictException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public TeacherAssignedToClassroomException(final String detail) {
        super("teacher-assigned-to-classroom", "Teacher is still assigned to a classroom", detail);
    }

}
