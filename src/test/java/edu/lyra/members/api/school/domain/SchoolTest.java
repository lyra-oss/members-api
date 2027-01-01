package edu.lyra.members.api.school.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SchoolTest {

    // What Hibernate calls before it writes the row.
    @Test
    void keysTheNameThatListsSortByBeforeItIsWritten() {
        final School school = new School();
        school.setName("Ñica");

        school.keyTheNames();

        assertThat(school.getNameOrder()).isEqualTo("n~ica");
    }

}
