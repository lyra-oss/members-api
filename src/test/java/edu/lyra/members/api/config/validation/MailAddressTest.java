package edu.lyra.members.api.config.validation;

import java.util.List;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class MailAddressTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "maria.garcia@example.com", "a@b", "o'neil+school@mail-1.example.org", "}j?k=?*wfh@xn--espaa-rta.es"
    })
    void anAddressIsAccepted(final String mail) {
        assertThat(messagesFor(mail)).isEmpty();
    }

    private static List<String> messagesFor(final String mail) {
        try(ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator().validate(new Contact(mail)).stream().map(ConstraintViolation::getMessage)
                          .toList();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", " ", "maria", "maria@", "@example.com", "maria@example.com*", "maria@-example.com", "maria@a..com",
            "ma ria@example.com", "maria@example.com ", "maría@example.com", "maria@[127.0.0.1]", "maria..g@a.com"
    })
    void anythingElseIsNot(final String mail) {
        assertThat(messagesFor(mail)).containsExactly("must be a well-formed email address");
    }

    @Test
    void anAddressHasALimit() {
        final String domain = "a.".repeat(97) + "com";
        assertThat(messagesFor("ab@" + domain)).isEmpty();
        assertThat(messagesFor("abc@" + domain + ".es")).containsExactly("length must be between 0 and 200");
    }

    private record Contact(@MailAddress String mail) {}

}
