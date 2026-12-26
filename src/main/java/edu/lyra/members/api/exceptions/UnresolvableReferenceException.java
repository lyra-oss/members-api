package edu.lyra.members.api.exceptions;

/**
 * A request references another resource by id (e.g. a classroom's school) and that id does not match any
 * existing record.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class UnresolvableReferenceException
        extends BusinessRuleException {

    /**
     * Creates the exception.
     *
     * @param detail which reference could not be resolved
     */
    public UnresolvableReferenceException(final String detail) {
        super("unresolvable-reference", "Referenced resource does not exist", detail);
    }

}
