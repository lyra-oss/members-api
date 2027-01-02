package edu.lyra.members.api.config.jpa;

import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;

/** The adults that the data of the JPA tests is made of, each named after its slug. */
final class SeededAdults {

    private SeededAdults() {}

    static Adult aTeacher(final String slug) {
        return adult(slug).teacher(true).build();
    }

    static Adult aParent(final String slug) {
        return adult(slug).parent(true).build();
    }

    private static Adult.AdultBuilder adult(final String slug) {
        return Adult.builder().id(UUID.randomUUID()).name(slug).surname(slug).mail(slug + "@example.com");
    }

}
