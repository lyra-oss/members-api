package edu.lyra.members.api.kid.exceptions;

import edu.lyra.members.api.exceptions.ConflictException;

/**
 * A classroom is deleted while kids are still enrolled in it.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class ClassroomHasKidsException
        extends ConflictException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public ClassroomHasKidsException(final String detail) {
        super("classroom-has-kids", "Classroom still has kids enrolled", detail);
    }

}
