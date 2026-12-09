package edu.lyra.members.api.person.exceptions;

import edu.lyra.members.api.exceptions.ConflictException;

/**
 * Someone registers for a role they already hold.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class AlreadyRegisteredException
        extends ConflictException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public AlreadyRegisteredException(final String detail) {
        super("already-registered", "Already registered", detail);
    }

}
