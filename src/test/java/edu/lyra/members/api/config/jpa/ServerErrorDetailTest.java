package edu.lyra.members.api.config.jpa;

import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.schema.SchemaDatabases;
import jakarta.persistence.EntityManager;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * PostgreSQL says in the detail of an error which values broke a rule, and Hibernate logs what the driver tells it.
 * The application's settings make the driver leave the detail, and the personal data in it, out of every message.
 */
@DataJpaTest(properties = "spring.jpa.properties.jakarta.persistence.schema-generation.database.action=none")
@Import(FixedAuditorConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring")
class ServerErrorDetailTest {

    private static final String MAIL = "ana.gil@example.com";

    @Autowired
    private EntityManager em;

    @Autowired
    private AdultRepository adultRepository;

    static boolean dockerIsHereOrThisIsCi() {
        return System.getenv("CI") != null || DockerClientFactory.instance().isDockerAvailable();
    }

    @DynamicPropertySource
    static void migratedDatabase(final DynamicPropertyRegistry registry) {
        SchemaDatabases.register(registry, SchemaDatabases.migrated("server_error_detail"));
    }

    private void store() {
        this.adultRepository.save(Adult.builder().id(UUID.randomUUID()).name("Ana").surname("Gil").mail(MAIL)
                                       .parent(true).build());
        this.em.flush();
    }

    @Test
    void aMailThatIsTakenReachesNeitherTheLogNorTheFailure(final CapturedOutput output) {
        this.store();

        assertThatExceptionOfType(ConstraintViolationException.class)
                .isThrownBy(this::store)
                .satisfies(failure -> assertThat(failure).hasStackTraceContaining("uk_adults_email"))
                .satisfies(failure -> assertThat(failure.getSQLException().getMessage()).doesNotContain(MAIL));
        assertThat(output).contains("23505", "uk_adults_email").doesNotContain(MAIL);
    }

}
