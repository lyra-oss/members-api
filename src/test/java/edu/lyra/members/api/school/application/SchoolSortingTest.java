package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.config.jpa.FixedAuditorConfiguration;
import edu.lyra.members.api.environment.TestEnvironmentConfiguration;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.DockerClientFactory;

import static org.assertj.core.api.Assertions.assertThat;

/** The order of a list of names on a database that compares text byte by byte, as Aurora DSQL does. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ TestEnvironmentConfiguration.class, FixedAuditorConfiguration.class })
@EnabledIf("dockerIsHereOrThisIsCi")
@Tag("spring")
class SchoolSortingTest {

    @Autowired private SchoolRepository     schools;
    @Autowired private SchoolViewRepository views;

    static boolean dockerIsHereOrThisIsCi() {
        return System.getenv("CI") != null || DockerClientFactory.instance().isDockerAvailable();
    }

    @Test
    void sortsNamesAsAPersonDoes() {
        UUID first = null;
        for(final String name : List.of("Zurbarán", "Ñica", "ana", "Nuria", "Ola", "Ángel", "Ana", "Éire")) {
            final School school = new School();
            school.setName(name);
            final UUID id = this.schools.save(school).getId();
            first = first == null ? id : first;
        }

        assertThat(School.ORDER.page(PageRequest.of(0, 10), this.views::findAll))
                .extracting(SchoolView::name)
                .containsExactly("Ana", "ana", "Ángel", "Éire", "Nuria", "Ñica", "Ola", "Zurbarán");
        assertThat(School.ORDER.page(PageRequest.of(0, 3, Sort.by(Sort.Direction.DESC, "name")), this.views::findAll))
                .extracting(SchoolView::name)
                .containsExactly("Zurbarán", "Ola", "Ñica");

        final School renamed = this.schools.findById(first).orElseThrow();
        renamed.setName("Óscar");
        this.schools.save(renamed);
        assertThat(School.ORDER.page(PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "name")), this.views::findAll))
                .extracting(SchoolView::name)
                .containsExactly("Óscar", "Ola");
    }

}
