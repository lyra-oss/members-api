package edu.lyra.members.api.school.exceptions;

import edu.lyra.members.api.exceptions.ProblemException;
import edu.lyra.members.api.exceptions.ProblemKind;

/**
 * Someone is appointed director of a school whose staff they are not on.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class DirectorNotOnStaffException
        extends ProblemException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public DirectorNotOnStaffException(final String detail) {
        super(ProblemKind.BUSINESS_RULE, "director-not-on-staff", "Teacher does not work at the school", detail);
    }

}
