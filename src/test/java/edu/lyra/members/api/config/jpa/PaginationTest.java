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
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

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
                     page -> this.kidRepository.findByParentId(this.parentId, inOrder(Kid.ORDER, page)),
                     Kid::getId);
    }

    @Test
    void aClassroomsKidsArePagedAtAConstantCost() {
        assertPaging("a classroom's kids", this.kidIdsByName,
                     page -> this.kidRepository.findByClassroomId(this.classroomId, inOrder(Kid.ORDER, page)),
                     Kid::getId);
    }

    @Test
    void parentsArePagedAtAConstantCost() {
        assertPaging("parents", this.parentIds,
                     page -> this.adultRepository.findByParentTrue(inOrder(Adult.ORDER, page)), Adult::getId);
    }

    @Test
    void aParentsKidsComeBackInNameOrderAcrossPageBoundaries() {
        final List<String> names = new ArrayList<>();
        for(int page = 0; page * PAGE_SIZE < KIDS; page++) {
            this.kidRepository.findByParentId(this.parentId, inOrder(Kid.ORDER, page))
                              .forEach(kid -> names.add(kid.getName()));
        }
        assertEquals(names.stream().sorted().toList(), names,
                     "ordering must hold across page boundaries, not only " + "within a page");
    }

    @Test
    void theOrderThatIsAskedForReplacesTheUsualOne() {
        final Pageable last = Kid.ORDER.of(PageRequest.of(0, KIDS, Sort.by(Sort.Direction.DESC, "name")));
        assertEquals(this.kidIdsByName.reversed(),
                     this.kidRepository.findByParentId(this.parentId, last).map(Kid::getId).getContent());
    }

    @Test
    void anOutOfRangePageIsEmptyAndStillReportsTheRealTotal() {
        final Page<Kid> page = this.kidRepository.findByParentId(this.parentId, inOrder(Kid.ORDER, 99));
        assertTrue(page.getContent().isEmpty(), "a page past the end must be empty");
        assertEquals(KIDS, page.getTotalElements(), "a page past the end must still report the real total");
    }

}
