package edu.lyra.members.api.config.jpa;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Pins the number of SQL statements the paged read paths issue.
 *
 * <p>These assertions are the guard for the fetch plan of the domain model. Every {@code @ManyToOne}/{@code @OneToOne}
 * is lazy, and the two role listings join-fetch the {@code Adult} they render, so a page costs one query plus its
 * count regardless of how many distinct parents, classrooms or schools the page spans. Making an association eager
 * again, or dropping an {@code @EntityGraph}, turns a page back into one query per row: the counts below move and these
 * tests fail.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@DataJpaTest(properties = { "spring.jpa.properties.hibernate.generate_statistics=true" })
@Import(FixedAuditorConfiguration.class)
@Tag("spring")
public abstract class FetchPlanFixture {

    protected static final int PAGE_SIZE = 20;

    protected static final Pageable FIRST_PAGE = PageRequest.of(0, PAGE_SIZE);

    /**
     * One query for the page plus one for its total. Spring Data only skips the count query when the page is not full,
     * and every page built here is exactly full.
     */
    protected static final long QUERY_PLUS_COUNT = 2L;

    @Autowired
    protected TestEntityManager entityManager;

    @Autowired
    protected EntityManager em;

    @Autowired
    protected KidRepository kidRepository;

    @Autowired
    protected AdultRepository adultRepository;

    protected UUID prolificParentId;

    @BeforeEach
    void seedOneDistinctGraphPerKid() {
        Classroom lastClassroom = null;
        for(int i = 0; i < PAGE_SIZE; i++) {
            final School school = new School();
            school.setName("school-" + i);
            this.entityManager.persist(school);

            final Adult tutor = aTeacher("tutor-" + i);
            this.entityManager.persist(tutor);

            final Classroom classroom = new Classroom();
            classroom.setCourse(1);
            classroom.setGroup("A");
            classroom.setSchool(school);
            classroom.setTutorId(tutor.getId());
            this.entityManager.persist(classroom);

            final Adult parent = aParent("parent-" + i);
            this.entityManager.persist(parent);

            this.entityManager.persist(aKid("kid-" + i, i, parent, classroom));
            lastClassroom = classroom;
        }

        // One parent with a full page of kids, so the paged lookup below is a full page and keeps its count query.
        final Adult prolific = aParent("prolific");
        this.entityManager.persist(prolific);
        for(int i = 0; i < PAGE_SIZE; i++) {
            this.entityManager.persist(aKid("sibling-" + i, i, prolific, lastClassroom));
        }
        this.prolificParentId = prolific.getId();

        this.entityManager.flush();
        this.entityManager.clear();
    }

    protected static Adult aTeacher(final String slug) {
        return Adult.builder().id(UUID.randomUUID()).name(slug).surname(slug).mail(slug + "@example.com").teacher(true)
                     .build();
    }

    protected static Adult aParent(final String slug) {
        return Adult.builder().id(UUID.randomUUID()).name(slug).surname(slug).mail(slug + "@example.com").parent(true)
                     .build();
    }

    protected static Kid aKid(final String name, final int offset, final Adult parent, final Classroom classroom) {
        final Kid kid = new Kid();
        kid.setName(name);
        kid.setSurname(name);
        kid.setBirthdate(LocalDate.of(2015, 1, 1).plusDays(offset));
        kid.setParentId(parent.getId());
        kid.setClassroomId(classroom.getId());
        return kid;
    }

    protected Statistics clearedStatistics() {
        final Statistics statistics = this.em.unwrap(Session.class).getSessionFactory().getStatistics();
        statistics.clear();
        return statistics;
    }

}
