package edu.lyra.members.api.exceptions;

import lombok.Getter;

/**
 * The request is well formed but breaks a business rule.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Getter
public abstract class BusinessRuleException
        extends RuntimeException {

    private final String problem;
    private final String title;

    /**
     * Creates the exception.
     *
     * @param problem a stable, machine-readable name of the problem
     * @param title   a short summary, the same for every occurrence
     * @param detail  what went wrong this time
     */
    protected BusinessRuleException(final String problem, final String title, final String detail) {
        super(detail);
        this.problem = problem;
        this.title   = title;
    }

}
