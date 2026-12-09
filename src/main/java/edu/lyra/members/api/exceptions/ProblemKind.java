package edu.lyra.members.api.exceptions;

/**
 * What sort of failure a {@link ProblemException} reports, so that any protocol can answer it in its own terms.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public enum ProblemKind {

    /** The request clashes with the current state of the data, and may succeed once that state changes. */
    CONFLICT,

    /** The request is well formed but breaks a rule of the business. */
    BUSINESS_RULE,

    /** The request refers to a resource that does not exist. */
    UNRESOLVABLE_REFERENCE

}
