package edu.lyra.members.api.exceptions;

/**
 * The request is well formed but breaks a business rule.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public abstract class BusinessRuleException
        extends ProblemException {

    /**
     * Creates the exception.
     *
     * @param problem a stable, machine-readable name of the problem
     * @param title   a short summary, the same for every occurrence
     * @param detail  what went wrong this time
     */
    protected BusinessRuleException(final String problem, final String title, final String detail) {
        super(problem, title, detail);
    }

}
