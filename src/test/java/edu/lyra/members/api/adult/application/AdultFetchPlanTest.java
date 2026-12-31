package edu.lyra.members.api.adult.application;

import java.util.List;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.jpa.FetchPlanFixture;
import edu.lyra.members.api.config.jpa.FixedAuditorConfiguration;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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
class AdultFetchPlanTest
        extends FetchPlanFixture {

    @Autowired
    private AdultViewRepository adultViews;

    @Test
    void listingParentsCostsOneQueryAndItsCount() {
        final Statistics statistics = this.clearedStatistics();

        final List<AdultView> parents = this.adultViews.findParents(FIRST_PAGE).getContent();

        assertEquals(PAGE_SIZE, parents.size());
        assertEquals(QUERY_PLUS_COUNT, statistics.getPrepareStatementCount(),
                     "a parent is a single row, so a page of them is one query plus its count");
    }

    @Test
    void listingTeachersCostsOneQueryAndItsCount() {
        final Statistics statistics = this.clearedStatistics();

        final List<AdultView> teachers = this.adultViews.findTeachers(FIRST_PAGE).getContent();

        assertEquals(PAGE_SIZE, teachers.size());
        assertEquals(QUERY_PLUS_COUNT, statistics.getPrepareStatementCount(),
                     "a teacher is a single row, so a page of them is one query plus its count");
    }

}
