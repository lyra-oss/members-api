package edu.lyra.members.api.school.exceptions;

import edu.lyra.members.api.exceptions.BusinessRuleException;

/**
 * A teacher is linked to a classroom of a school they do not work at.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class SchoolMismatchException
        extends BusinessRuleException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public SchoolMismatchException(final String detail) {
        super("school-mismatch", "Teacher does not belong to classroom's school", detail);
    }

}
