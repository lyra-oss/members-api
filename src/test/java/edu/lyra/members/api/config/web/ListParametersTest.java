package edu.lyra.members.api.config.web;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class ListParametersTest {

    private final ListParameters accepted = new ListParameters(List.of("id", "name"));

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
                                            page | 0
                                            page | 1073741
                                            size | 1
                                            size | 2000
                                            sort | name
                                            sort | name,id
                                            sort | name,id,desc
                                            sort | id,asc
                                            """)
    void whatTheDescriptionSaysIsAccepted(final String name, final String value) {
        assertThat(this.accepted.accept(name, value)).isTrue();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
                                            page | -1
                                            page | 1073742
                                            page | 99999999999
                                            page | one
                                            page | ''
                                            size | 0
                                            size | 2001
                                            size | 1.5
                                            sort | surname
                                            sort | name,surname
                                            sort | name,down
                                            sort | asc
                                            sort | %
                                            sort | ''
                                            sort | name,id,name
                                            sort | name,id,name,desc
                                            sort | name,name
                                            sort | id,id,desc
                                            other | anything
                                            """)
    void anythingElseIsNot(final String name, final String value) {
        assertThat(this.accepted.accept(name, value)).isFalse();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
                                            name         | true
                                            name,id,desc | true
                                            id,asc       | true
                                            name,name    | false
                                            id,name,id   | false
                                            surname      | false
                                            """)
    void thePublishedPatternMatchesWhatIsAccepted(final String value, final boolean accept) {
        assertThat(value.matches(this.accepted.publishedSortPattern())).isEqualTo(accept);
        assertThat(this.accepted.accept("sort", value)).isEqualTo(accept);
    }

    @Test
    void aVeryLongOrderIsRefused() {
        assertThat(this.accepted.accept("sort", "name" + ",name".repeat(100_000))).isFalse();
    }

    @Test
    void aListIsSortedByTheFieldsItShows() {
        assertThat(ListParameters.of(OpenApiHandlers.of("page"))).contains(this.accepted);
        assertThat(ListParameters.of(OpenApiHandlers.of("pageOfOne"))).contains(this.accepted);
    }

    @Test
    void whatIsNotAListHasNone() {
        assertThat(ListParameters.of(OpenApiHandlers.of("plain"))).isEmpty();
        assertThat(ListParameters.of(OpenApiHandlers.of("get"))).isEmpty();
    }

}
