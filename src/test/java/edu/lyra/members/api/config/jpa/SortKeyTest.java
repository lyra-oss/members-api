package edu.lyra.members.api.config.jpa;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class SortKeyTest {

    // The third and the fourth are written with their accent and their tilde apart from the letter.
    @ParameterizedTest
    @CsvSource({ "Ángel, angel", "Ñica, n~ica", "A\u0301ngel, angel", "Man\u0303a, man~a", "Éire Ünal, eire unal",
            "Zoe, zoe", "한글, 한글" })
    void isTheTextInLowerCaseWithoutAccents(final String text, final String key) {
        assertThat(SortKey.of(text)).isEqualTo(key);
    }

}
