package edu.lyra.members.api.config.web;

import java.lang.annotation.Annotation;

import edu.lyra.members.api.config.validation.MailAddress;
import edu.lyra.members.api.config.validation.ReadableText;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextDescriptionTest {

    private static Schema<?> described(final String field)
            throws NoSuchFieldException {
        return describe(Texts.class.getDeclaredField(field).getDeclaredAnnotations());
    }

    private static Schema<?> describe(final Annotation... annotations) {
        final Schema<?>     property = new StringSchema();
        final AnnotatedType type     = new AnnotatedType(String.class).ctxAnnotations(annotations);
        assertThat(new TextDescription().customize(property, type)).isSameAs(property);
        return property;
    }

    @Test
    void aTextHasTheLengthOfItsField()
            throws NoSuchFieldException {
        assertThat(described("name")).isEqualTo(new StringSchema().maxLength(100));
    }

    @Test
    void anAddressHasAFormatAndAnExpressionToo()
            throws NoSuchFieldException {
        assertThat(described("mail")).isEqualTo(
                new StringSchema().format("email").pattern(MailAddress.PATTERN).maxLength(200));
    }

    @Test
    void anyOtherPropertyHasNone()
            throws NoSuchFieldException {
        assertThat(described("other")).isEqualTo(new StringSchema());
        assertThat(describe((Annotation[]) null)).isEqualTo(new StringSchema());
    }

    private record Texts(@ReadableText(max = 100) String name, @MailAddress String mail,
                         @Deprecated String other) {}

}
