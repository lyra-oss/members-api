package edu.lyra.members.api.environment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class LatencyTest {

    // Toxiproxy adds from middle - jitter to middle + jitter - 1.
    @ParameterizedTest
    @CsvSource({"0, 0, 0", "5, 5, 0", "0-1, 1, 1", "20-79, 50, 30", "7-7, 7, 0"})
    void isTheSameRangeForToxiproxy(final String text, final int middle, final int jitter) {
        final Latency latency = Latency.parse(text);

        assertThat(latency.middle()).isEqualTo(middle);
        assertThat(latency.jitter()).isEqualTo(jitter);
    }

    @Test
    void neverAddsMoreThanItsEnd() {
        final Latency latency = Latency.parse("0-2");

        assertThat(latency.middle() + latency.jitter() - 1).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "fast", "-5", "1.5", "5-", "5 - 9", "9-5"})
    void refusesWhatIsNoLatency(final String text) {
        assertThatIllegalArgumentException().isThrownBy(() -> Latency.parse(text));
    }

}
