package edu.lyra.members.api.config.jpa;

import java.util.ArrayList;
import java.util.List;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that every paged repository read slices its result set correctly and at a constant cost.
 *
 * <p>The Cucumber suite already pages the five top-level listings over HTTP. What it never pages are the scoped reads
 * behind the association endpoints, and those are the ones that can go wrong quietly:
 *
 * <ul>
 *     <li>{@code isTaughtOrTutoredBy} joins a to-many to tell whether a teacher is in a classroom, and must answer
 *     for the tutor and for each member of the staff alike;</li>
 *     <li>three of these reads carry an {@code @EntityGraph}, and a fetch plan that multiplied rows would break
 *     {@code LIMIT} and the count with it.</li>
 * </ul>
 *
 * <p>Each assertion therefore covers both halves of the contract: the pages partition the result set exactly once,
 * and paging costs one query plus its count however many rows the joins produce underneath. Spring Data skips the
 * count when a page comes back short, so a full page costs two statements and a short final page costs one.
 *
 * @author Esteban Cristóbal Rodríguez
 */
@DataJpaTest(properties = { "spring.jpa.properties.hibernate.generate_statistics=true" })
@Import(FixedAuditorConfiguration.class)
@Tag("spring")
class PaginationTest
        extends PaginationFixture {

    @Test
    void aParentsKidsArePagedInNameOrderAtAConstantCost() {
        assertPaging("a parent's kids", this.kidIdsByName,
                     page -> this.kidRepository.findByParentIdOrderByNameAsc(this.parentId,
                                                                             PageRequest.of(page, PAGE_SIZE)),
                     Kid::getId);
    }

    @Test
    void aClassroomsKidsArePagedAtAConstantCost() {
        assertPaging("a classroom's kids", this.kidIdsByName,
                     page -> this.kidRepository.findByClassroomIdOrderByNameAsc(this.classroomId,
                                                                                PageRequest.of(page, PAGE_SIZE)),
                     Kid::getId);
    }

    @Test
    void parentsArePagedAtAConstantCost() {
        assertPaging("parents", this.parentIds,
                     page -> this.adultRepository.findParents(PageRequest.of(page, PAGE_SIZE)), Adult::getId);
    }

    @Test
    void aParentsKidsComeBackInNameOrderAcrossPageBoundaries() {
        final List<String> names = new ArrayList<>();
        for(int page = 0; page * PAGE_SIZE < KIDS; page++) {
            this.kidRepository.findByParentIdOrderByNameAsc(this.parentId, PageRequest.of(page, PAGE_SIZE))
                              .forEach(kid -> names.add(kid.getName()));
        }
        assertEquals(names.stream().sorted().toList(), names,
                     "ordering must hold across page boundaries, not only " + "within a page");
    }

    @Test
    void anOutOfRangePageIsEmptyAndStillReportsTheRealTotal() {
        final Page<Kid> page =
                this.kidRepository.findByParentIdOrderByNameAsc(this.parentId, PageRequest.of(99, PAGE_SIZE));
        assertTrue(page.getContent().isEmpty(), "a page past the end must be empty");
        assertEquals(KIDS, page.getTotalElements(), "a page past the end must still report the real total");
    }

}
