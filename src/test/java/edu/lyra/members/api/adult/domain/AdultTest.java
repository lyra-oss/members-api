package edu.lyra.members.api.adult.domain;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AdultTest {

    @Test
    void theBuilderKeepsEveryValueItIsGiven() {
        final UUID id = UUID.randomUUID();

        final Adult adult = Adult.builder().id(id).name("Marta").surname("Gil").mail("marta@example.com")
                                 .parent(true).teacher(true).build();

        assertThat(adult)
                .extracting(Adult::getId, Adult::getName, Adult::getSurname, Adult::getMail, Adult::isParent,
                        Adult::isTeacher)
                .containsExactly(id, "Marta", "Gil", "marta@example.com", true, true);
    }

    // What Hibernate calls before it writes the row.
    @Test
    void keysTheTextsThatListsSortByBeforeItIsWritten() {
        final Adult adult = Adult.builder().name("Ángel").surname("Núñez").mail("A.Nunez@example.com").build();

        adult.keyTheTexts();

        assertThat(adult)
                .extracting(Adult::getNameOrder, Adult::getSurnameOrder, Adult::getMailOrder)
                .containsExactly("angel", "nun~ez", "a.nunez@example.com");
    }

}
