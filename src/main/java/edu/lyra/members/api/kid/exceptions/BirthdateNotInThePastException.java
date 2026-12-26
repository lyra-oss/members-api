package edu.lyra.members.api.kid.exceptions;

import java.time.LocalDate;

import edu.lyra.members.api.exceptions.BusinessRuleException;

/**
 * A kid is said to be born today or later.
 *
 * @author Esteban Cristóbal Rodríguez
 */
public class BirthdateNotInThePastException
        extends BusinessRuleException {

    /**
     * Creates the exception.
     *
     * @param birthdate the date of birth
     */
    public BirthdateNotInThePastException(final LocalDate birthdate) {
        super("birthdate-not-in-the-past", "Date of birth is not in the past", birthdate + " is not in the past");
    }

}
