package edu.lyra.members.api.config.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Email;
import org.hibernate.validator.constraints.CodePointLength;

/**
 * An email address that mail can be sent to: {@code @Email} alone accepts domains that can't exist.
 *
 * <p>It accepts {@code null}: add {@code @NotNull} to a field that is not optional.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Documented
@CodePointLength(max = MailAddress.MAX)
@Constraint(validatedBy = {})
@Email(regexp = MailAddress.PATTERN)
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER })
public @interface MailAddress {

    /** What a browser accepts: the expression that the HTML standard gives for {@code <input type="email">}. */
    String PATTERN = "^[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+" +
                     "@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?" +
                     "(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$";

    /** The largest number of characters. */
    int MAX = 200;

    /**
     * @return the message, which Bean Validation requires but does not use: each rule above has its own
     */
    String message() default "must be an email address";

    /**
     * @return the validation groups this constraint belongs to
     */
    Class<?>[] groups() default {};

    /**
     * @return the payload associated with this constraint
     */
    Class<? extends Payload>[] payload() default {};

}
