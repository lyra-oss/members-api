package edu.lyra.members.api.config.jpa;

import java.util.UUID;

import org.hibernate.Session;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import jakarta.persistence.EntityManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * An adult's id comes from their token, so it is known before the row exists. The version, null until then, is what
 * tells such an entity from a stored one.
 */
@DataJpaTest(properties = { "spring.jpa.properties.hibernate.generate_statistics=true" })
@Import(FixedAuditorConfiguration.class)
@Tag("spring")
class AssignedIdInsertTest {

    @Autowired
    private EntityManager em;

    @Autowired
    private AdultRepository adultRepository;

    private static Adult adult(final UUID id, final boolean parent) {
        return Adult.builder().id(id).name("Ana").surname("Gil").mail(id + "@example.com").parent(parent)
                    .teacher(! parent).build();
    }

    @Test
    void insertsANewRowWithoutReadingItFirst() {
        final Statistics statistics = this.em.unwrap(Session.class).getSessionFactory().getStatistics();
        statistics.clear();

        this.adultRepository.save(adult(UUID.randomUUID(), true));
        this.em.flush();

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    /** As when the same person signs up twice at once: the second must not replace what the first stored. */
    @Test
    void refusesANewRowWithTheIdOfAStoredOne() {
        final UUID id = UUID.randomUUID();
        this.adultRepository.save(adult(id, true));
        this.em.flush();
        this.em.clear();

        this.adultRepository.save(adult(id, false));

        assertThatExceptionOfType(ConstraintViolationException.class).isThrownBy(this.em::flush);
    }

}
