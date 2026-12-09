package edu.lyra.members.api.person.exceptions;

import edu.lyra.members.api.exceptions.ProblemException;
import edu.lyra.members.api.exceptions.ProblemKind;

/**
 * Someone registers for a role they already hold.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class AlreadyRegisteredException
        extends ProblemException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public AlreadyRegisteredException(final String detail) {
        super(ProblemKind.CONFLICT, "already-registered", "Already registered", detail);
    }

}
