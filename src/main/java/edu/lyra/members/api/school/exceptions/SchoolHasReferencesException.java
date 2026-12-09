package edu.lyra.members.api.school.exceptions;

import edu.lyra.members.api.exceptions.ProblemException;
import edu.lyra.members.api.exceptions.ProblemKind;

/**
 * A school is deleted while it still has classrooms or staff.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class SchoolHasReferencesException
        extends ProblemException {

    /**
     * Creates the exception.
     *
     * @param detail what went wrong this time
     */
    public SchoolHasReferencesException(final String detail) {
        super(ProblemKind.CONFLICT, "school-has-references", "School still has classrooms or teachers linked", detail);
    }

}
