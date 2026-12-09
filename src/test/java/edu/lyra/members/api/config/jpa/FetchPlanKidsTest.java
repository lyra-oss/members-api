package edu.lyra.members.api.config.jpa;

import java.util.List;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.kid.domain.Kid;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
class FetchPlanKidsTest
        extends FetchPlanFixture {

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
    void countingAParentsKidsLoadsNoKids() {
        final Statistics statistics = this.clearedStatistics();

        final long kids = this.kidRepository.countByParentId(this.prolificParentId);

        assertEquals(PAGE_SIZE, kids);
        assertEquals(1L, statistics.getPrepareStatementCount(), "counting must be a single statement");
        assertEquals(0L, statistics.getEntityLoadCount(),
                     "the delete guards must count in the database, never load the rows they are counting");
    }

}
