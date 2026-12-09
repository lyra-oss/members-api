package edu.lyra.members.api.exceptions;

import lombok.Getter;

/**
 * A request references another resource by id (e.g. a classroom's school) and that id does not match any
 * existing record.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Getter
public class UnresolvableReferenceException
        extends RuntimeException {

    private final String problem;
    private final String title;

    /**
     * Creates the exception.
     *
     * @param detail which reference could not be resolved
     */
    public UnresolvableReferenceException(final String detail) {
        super(detail);
        this.problem = "unresolvable-reference";
        this.title   = "Referenced resource does not exist";
    }

}
