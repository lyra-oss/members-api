package edu.lyra.members.api.kid.exceptions;

import edu.lyra.members.api.exceptions.ProblemException;
import edu.lyra.members.api.exceptions.ProblemKind;

/**
 * A classroom is deleted while kids are still enrolled in it.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class ClassroomHasKidsException
        extends ProblemException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public ClassroomHasKidsException(final String detail) {
        super(ProblemKind.CONFLICT, "classroom-has-kids", "Classroom still has kids enrolled", detail);
    }

}
