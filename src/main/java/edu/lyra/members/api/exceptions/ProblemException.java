package edu.lyra.members.api.exceptions;

import lombok.Getter;

/**
 * A request that cannot be honoured, described so that any protocol can report it.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Getter
public abstract class ProblemException
        extends RuntimeException {

    private final ProblemKind kind;
    private final String problem;
    private final String title;

    /**
     * Creates the exception.
     *
     * @param kind    what sort of failure it is
     * @param problem a stable, machine-readable name of the problem, such as {@code parent-has-kids}
     * @param title   a short summary, the same for every occurrence
     * @param detail  what went wrong this time
     */
    protected ProblemException(final ProblemKind kind, final String problem, final String title, final String detail) {
        super(detail);
        this.kind    = kind;
        this.problem = problem;
        this.title   = title;
    }

}
