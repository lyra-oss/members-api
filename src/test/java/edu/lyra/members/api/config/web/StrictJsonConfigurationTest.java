package edu.lyra.members.api.config.web;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StrictJsonConfigurationTest {

    private final JsonMapper mapper = strictMapper();

    private static JsonMapper strictMapper() {
        final JsonMapper.Builder builder = JsonMapper.builder();
        new StrictJsonConfiguration().declaredTypesOnly().customize(builder);
        return builder.build();
    }

    @Test
    void theDeclaredTypesAreRead() {
        assertThat(this.mapper.readValue("""
                                         {"id": "c4a81f07-6e2d-4b93-8d15-7a3e9b0c1f62", "name": "Pablo", "course": 3,
                                          "birthdate": "2019-04-12"}
                                         """, Body.class))
                .isEqualTo(new Body(UUID.fromString("c4a81f07-6e2d-4b93-8d15-7a3e9b0c1f62"), "Pablo", 3,
                                    LocalDate.of(2019, 4, 12)));
    }

    @ParameterizedTest
    @ValueSource(strings = { "3", "3.0", "30e-1", "0.3E1" })
    void aWholeNumberCanBeWrittenInAnyWay(final String number) {
        assertThat(this.mapper.readValue("{\"course\": %s}".formatted(number), Body.class).course()).isEqualTo(3);
    }

    @Test
    void aFieldThatIsLeftOutIsNotNull() {
        assertThat(this.mapper.readValue("{\"name\": \"Pablo\"}", Body.class))
                .isEqualTo(new Body(null, "Pablo", null, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\": false}", "{\"name\": 7}", "{\"name\": 1.5}", "{\"name\": null}", "{\"name\": [\"Pablo\"]}",
            "{\"course\": \"3\"}", "{\"course\": 3.5}", "{\"course\": 3000000000.0}", "{\"course\": 1e999999999}",
            "{\"course\": 3000000000}", "{\"course\": true}", "{\"course\": \"\"}",
            "{\"birthdate\": 0}", "{\"birthdate\": \"\"}", "{\"birthdate\": [2019, 4, 12]}",
            "{\"course\": null}", "{\"birthdate\": null}", "{\"id\": null}", "null",
            "{\"id\": \"\"}", "{\"id\": 1}", "{\"birthdate\": []}"
    })
    void anyOtherTypeIsRefused(final String body) {
        assertThatThrownBy(() -> this.mapper.readValue(body, Body.class)).isInstanceOf(JacksonException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = { "\\ud83d", "A\\ude00B", "\\ude00\\ud83d" })
    void halfOfACharacterIsNotAText(final String text) {
        final String body = "{\"name\": \"%s\"}".formatted(text);
        assertThatThrownBy(() -> this.mapper.readValue(body, Body.class))
                .isInstanceOf(MismatchedInputException.class).hasMessageContaining("half of a character");
    }

    @Test
    void aWholeCharacterIsAText() {
        assertThat(this.mapper.readValue("{\"name\": \"\\ud83d\\ude00\"}", Body.class).name()).isEqualTo("😀");
    }

    @Test
    void theRefusalSaysWhy() {
        assertThatThrownBy(() -> this.mapper.readValue("{\"name\": null}", Body.class))
                .isInstanceOf(MismatchedInputException.class).hasMessageContaining("leave the field out");
    }

    private record Body(UUID id, String name, Integer course, LocalDate birthdate) {}

}
