package edu.lyra.members.api.config.jpa;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.School;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins the number of SQL statements the paged read paths issue.
 *
 * <p>These assertions are the guard for the fetch plan of the domain model. Every {@code @ManyToOne}/{@code @OneToOne}
 * is lazy, and the two role listings join-fetch the {@code Person} they render, so a page costs one query plus its
 * count regardless of how many distinct parents, classrooms or schools the page spans. Making an association eager
 * again, or dropping an {@code @EntityGraph}, turns a page back into one query per row: the counts below move and these
 * tests fail.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@DataJpaTest(properties = { "spring.jpa.properties.hibernate.generate_statistics=true" })
@Import(FixedAuditorConfiguration.class)
@Tag("spring")
class FetchPlanTest {

    private static final int PAGE_SIZE = 20;

    private static final Pageable FIRST_PAGE = PageRequest.of(0, PAGE_SIZE);

    /**
     * One query for the page plus one for its total. Spring Data only skips the count query when the page is not full,
     * and every page built here is exactly full.
     */
    private static final long QUERY_PLUS_COUNT = 2L;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private EntityManager em;

    @Autowired
    private KidRepository kidRepository;

    @Autowired
    private PersonRepository personRepository;

    private UUID prolificParentId;

    @BeforeEach
    void seedOneDistinctGraphPerKid() {
        Classroom lastClassroom = null;
        for(int i = 0; i < PAGE_SIZE; i++) {
            final School school = new School();
            school.setName("school-" + i);
            this.entityManager.persist(school);

            final Person tutor = aTeacher("tutor-" + i);
            this.entityManager.persist(tutor);

            final Classroom classroom = new Classroom();
            classroom.setCourse(1);
            classroom.setGroup("A");
            classroom.setSchool(school);
            classroom.setTutorId(tutor.getId());
            this.entityManager.persist(classroom);

            final Person parent = aParent("parent-" + i);
            this.entityManager.persist(parent);

            this.entityManager.persist(aKid("kid-" + i, i, parent, classroom));
            lastClassroom = classroom;
        }

        // One parent with a full page of kids, so the paged lookup below is a full page and keeps its count query.
        final Person prolific = aParent("prolific");
        this.entityManager.persist(prolific);
        for(int i = 0; i < PAGE_SIZE; i++) {
            this.entityManager.persist(aKid("sibling-" + i, i, prolific, lastClassroom));
        }
        this.prolificParentId = prolific.getId();

        this.entityManager.flush();
        this.entityManager.clear();
    }

    private static Person aTeacher(final String slug) {
        return Person.builder().id(UUID.randomUUID()).name(slug).surname(slug).mail(slug + "@example.com").teacher(true)
                     .build();
    }

    private static Person aParent(final String slug) {
        return Person.builder().id(UUID.randomUUID()).name(slug).surname(slug).mail(slug + "@example.com").parent(true)
                     .build();
    }

    private static Kid aKid(final String name, final int offset, final Person parent, final Classroom classroom) {
        final Kid kid = new Kid();
        kid.setName(name);
        kid.setSurname(name);
        kid.setBirthdate(LocalDate.of(2015, 1, 1).plusDays(offset));
        kid.setParentId(parent.getId());
        kid.setClassroomId(classroom.getId());
        return kid;
    }

    @Test
    void listingKidsCostsOneQueryAndItsCountHoweverManyParentsThePageSpans() {
        final Statistics statistics = this.clearedStatistics();

        final List<Kid> kids = this.kidRepository.findAll(FIRST_PAGE).getContent();

        assertEquals(PAGE_SIZE, kids.size());
        assertEquals(QUERY_PLUS_COUNT, statistics.getPrepareStatementCount(),
                     "a page of kids must not trigger a query per distinct parent or classroom");
        assertEquals(PAGE_SIZE, statistics.getEntityLoadCount(),
                     "only the kids themselves are rendered, so nothing else may be loaded");
    }

    @Test
    void listingOneParentsKidsCostsOneQueryAndItsCount() {
        final Statistics statistics = this.clearedStatistics();

        final List<Kid> kids =
                this.kidRepository.findByParentIdOrderByNameAsc(this.prolificParentId, FIRST_PAGE).getContent();

        assertEquals(PAGE_SIZE, kids.size());
        assertEquals(QUERY_PLUS_COUNT, statistics.getPrepareStatementCount(),
                     "a parent's kids must not trigger a query per kid");
        assertEquals(PAGE_SIZE, statistics.getEntityLoadCount(),
                     "only the kids themselves are rendered, so their parent and classroom must stay unloaded");
    }

    @Test
    void listingParentsCostsOneQueryAndItsCount() {
        final Statistics statistics = this.clearedStatistics();

        final List<Person> parents = this.personRepository.findParents(FIRST_PAGE).getContent();

        assertEquals(PAGE_SIZE, parents.size());
        assertEquals(QUERY_PLUS_COUNT, statistics.getPrepareStatementCount(),
                     "a parent is a single row, so a page of them is one query plus its count");
    }

    private Statistics clearedStatistics() {
        final Statistics statistics = this.em.unwrap(Session.class).getSessionFactory().getStatistics();
        statistics.clear();
        return statistics;
    }

    @Test
    void listingTeachersCostsOneQueryAndItsCount() {
        final Statistics statistics = this.clearedStatistics();

        final List<Person> teachers = this.personRepository.findTeachers(FIRST_PAGE).getContent();

        assertEquals(PAGE_SIZE, teachers.size());
        assertEquals(QUERY_PLUS_COUNT, statistics.getPrepareStatementCount(),
                     "a teacher is a single row, so a page of them is one query plus its count");
    }

    @Test
    void countingAParentsKidsLoadsNoKids() {
        final Statistics statistics = this.clearedStatistics();

        final long kids = this.kidRepository.countByParentId(this.prolificParentId);

        assertEquals(PAGE_SIZE, kids);
        assertEquals(1L, statistics.getPrepareStatementCount(), "counting must be a single statement");
        assertEquals(0L, statistics.getEntityLoadCount(),
                     "the delete guards must count in the database, never load the rows they are counting");
    }

}
