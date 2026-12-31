package edu.lyra.members.api.exceptions;

/**
 * A list was asked for with a page, a size or an order that it does not have.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class InvalidListRequestException
        extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param detail what the list does not accept
     */
    public InvalidListRequestException(final String detail) {
        super(detail);
    }

}
