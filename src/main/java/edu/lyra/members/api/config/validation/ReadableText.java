package edu.lyra.members.api.config.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.OverridesAttribute;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Pattern;
import org.hibernate.validator.constraints.CodePointLength;

/**
 * A text that a person can read: not blank, and with no control characters (PostgreSQL can't store {@code U+0000}). It
 * counts characters as the specification of the API and the database do, so that an emoji is one, unlike {@code @Size}.
 *
 * <p>It accepts {@code null}: add {@code @NotNull} to a field that is not optional.
 *
 * <p>The expression takes blanks, a character that is not one, and then anything readable. No text can match it in two
 * ways, so a long one can't make it slow. Half of a character never gets here: the web layer's
 * {@code StrictDeserializer} refuses it, since the expression is part of the specification and not every language can
 * write one.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@Documented
@Constraint(validatedBy = {})
@CodePointLength
@Pattern(regexp = "^[\\x20\\xa0]*[^\\x00-\\x20\\x7f-\\xa0][^\\x00-\\x1f\\x7f-\\x9f]*$",
         message = "must not be blank or have control characters")
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER })
public @interface ReadableText {

    /**
     * @return the largest number of characters
     */
    @OverridesAttribute(constraint = CodePointLength.class, name = "max")
    int max();

    /**
     * @return the message, which Bean Validation requires but does not use: each rule above has its own
     */
    String message() default "must be a readable text";

    /**
     * @return the validation groups this constraint belongs to
     */
    Class<?>[] groups() default {};

    /**
     * @return the payload associated with this constraint
     */
    Class<? extends Payload>[] payload() default {};

}
