package edu.lyra.members.api.kid.exceptions;

import edu.lyra.members.api.exceptions.ConflictException;

/**
 * A parent role is removed while its holder still has kids.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class ParentHasKidsException
        extends ConflictException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public ParentHasKidsException(final String detail) {
        super("parent-has-kids", "Parent still has kids linked", detail);
    }

}
