package edu.lyra.members.api.exceptions;

import lombok.Getter;

/**
 * The request conflicts with the current state: something still depends on what it would change.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Getter
public abstract class ConflictException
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
    protected ConflictException(final String problem, final String title, final String detail) {
        super(detail);
        this.problem = problem;
        this.title   = title;
    }

}
