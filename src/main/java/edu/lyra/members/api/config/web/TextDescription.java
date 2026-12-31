package edu.lyra.members.api.config.web;

import java.lang.annotation.Annotation;

import edu.lyra.members.api.config.validation.MailAddress;
import edu.lyra.members.api.config.validation.ReadableText;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.PropertyCustomizer;

/**
 * Describes what Springdoc does not find by itself in a {@link ReadableText} and a {@link MailAddress}: it only knows
 * the length of {@code @Size}, which counts an emoji as two characters, and it does not read {@code @Email} in full.
 *
 * @author Esteban Cristóbal Rodríguez
 */
class TextDescription
        implements PropertyCustomizer {

    @Override
    public Schema<?> customize(final Schema property, final AnnotatedType type) {
        if(type.getCtxAnnotations() != null) {
            for(final Annotation annotation : type.getCtxAnnotations()) {
                describe(annotation, property);
            }
        }
        return property;
    }

    private static void describe(final Annotation annotation, final Schema<?> property) {
        switch(annotation) {
            case final ReadableText text -> property.setMaxLength(text.max());
            case final MailAddress _ -> property.format("email").pattern(MailAddress.PATTERN)
                                                .setMaxLength(MailAddress.MAX);
            default -> {
                // the other annotations are Springdoc's
            }
        }
    }

}
