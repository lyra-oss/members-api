package edu.lyra.members.api.config.web;

import java.util.List;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class ReadableTextTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "A", "Pablo García", " a leading blank", "a trailing blank ", "\u00a0x", "李", "😀", "😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀😀"
    })
    void aTextThatAPersonCanReadIsAccepted(final String text) {
        assertThat(messagesFor(text)).isEmpty();
    }

    private static List<String> messagesFor(final String text) {
        try(ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator().validate(new Texts(text, "present")).stream()
                          .map(ConstraintViolation::getMessage).toList();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", " ", " \u00a0 ", "\t", "A\u0000", "\u0001A", "A\nB", "A\u007f", "A\u0085B", "\ud83d", "A\ude00B"
    })
    void blanksControlCharactersAndHalvesAreNot(final String text) {
        assertThat(messagesFor(text)).containsExactly("must not be blank or have control characters");
    }

    @Test
    void anEmojiIsOneCharacter() {
        assertThat(messagesFor("😀".repeat(21))).containsExactly("length must be between 0 and 20");
    }

    @Test
    void onlyAFieldThatIsNotNullIsRequired() {
        try(ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(new Texts(null, null)))
                    .extracting(violation -> violation.getPropertyPath().toString(), ConstraintViolation::getMessage)
                    .containsExactly(tuple("required", "must not be null"));
        }
    }

    private record Texts(@ReadableText(max = 20) String optional,
                         @NotNull @ReadableText(max = 20) String required) {}

}
