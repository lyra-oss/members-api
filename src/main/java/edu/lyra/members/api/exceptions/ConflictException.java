package edu.lyra.members.api.exceptions;

/**
 * The request conflicts with the current state: something still depends on what it would change.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public abstract class ConflictException
        extends ProblemException {

    /**
     * Creates the exception.
     *
     * @param problem a stable, machine-readable name of the problem
     * @param title   a short summary, the same for every occurrence
     * @param detail  what went wrong this time
     */
    protected ConflictException(final String problem, final String title, final String detail) {
        super(problem, title, detail);
    }

}
