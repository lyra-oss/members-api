package edu.lyra.members.api.school.exceptions;

import edu.lyra.members.api.exceptions.BusinessRuleException;

/**
 * Someone is appointed director of a school whose staff they are not on.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class DirectorNotOnStaffException
        extends BusinessRuleException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public DirectorNotOnStaffException(final String detail) {
        super("director-not-on-staff", "Teacher does not work at the school", detail);
    }

}
