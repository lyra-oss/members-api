package edu.lyra.members.api.kid.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KidTest {

    // What Hibernate calls before it writes the row.
    @Test
    void keysTheNamesThatListsSortByBeforeItIsWritten() {
        final Kid kid = new Kid();
        kid.setName("Éire");
        kid.setSurname("Núñez");

        kid.keyTheNames();

        assertThat(kid).extracting(Kid::getNameOrder, Kid::getSurnameOrder).containsExactly("eire", "nun~ez");
    }

}
