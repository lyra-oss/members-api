package edu.lyra.members.api.school.exceptions;

import edu.lyra.members.api.exceptions.ProblemException;
import edu.lyra.members.api.exceptions.ProblemKind;

/**
 * A teacher is linked to a classroom of a school they do not work at.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class SchoolMismatchException
        extends ProblemException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public SchoolMismatchException(final String detail) {
        super(ProblemKind.BUSINESS_RULE, "school-mismatch", "Teacher does not belong to classroom's school", detail);
    }

}
