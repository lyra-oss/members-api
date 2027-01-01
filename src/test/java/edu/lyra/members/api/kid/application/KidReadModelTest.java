package edu.lyra.members.api.kid.application;

import java.util.ArrayList;
import java.util.List;

import edu.lyra.members.api.config.jpa.FixedAuditorConfiguration;
import edu.lyra.members.api.config.jpa.PaginationFixture;
import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the queries of kids select, and that their pages cost one query plus its count. */
@DataJpaTest(properties = { "spring.jpa.properties.hibernate.generate_statistics=true" })
@Import(FixedAuditorConfiguration.class)
@Tag("spring")
class KidReadModelTest
        extends PaginationFixture {

    @Autowired
    private KidViewRepository kidViews;

    @Test
    void aParentsKidsArePagedInNameOrderAtAConstantCost() {
        assertPaging("a parent's kids", this.kidIdsByName,
                     page -> this.kidViews.findByParentId(this.parentId, inOrder(Kid.ORDER, page)),
                     KidView::id);
    }

    @Test
    void aClassroomsKidsArePagedAtAConstantCost() {
        assertPaging("a classroom's kids", this.kidIdsByName,
                     page -> this.kidViews.findByClassroomId(this.classroomId, inOrder(Kid.ORDER, page)),
                     KidView::id);
    }

    @Test
    void aParentsKidsComeBackInNameOrderAcrossPageBoundaries() {
        final List<String> names = new ArrayList<>();
        for(int page = 0; page * PAGE_SIZE < KIDS; page++) {
            this.kidViews.findByParentId(this.parentId, inOrder(Kid.ORDER, page))
                              .forEach(kid -> names.add(kid.name()));
        }
        assertEquals(names.stream().sorted().toList(), names,
                     "ordering must hold across page boundaries, not only " + "within a page");
    }

    @Test
    void theOrderThatIsAskedForReplacesTheUsualOne() {
        final Pageable last = Kid.ORDER.of(PageRequest.of(0, KIDS, Sort.by(Sort.Direction.DESC, "name")));
        assertEquals(this.kidIdsByName.reversed(),
                     this.kidViews.findByParentId(this.parentId, last).map(KidView::id).getContent());
    }

    @Test
    void anOutOfRangePageIsEmptyAndStillReportsTheRealTotal() {
        final Page<KidView> page = this.kidViews.findByParentId(this.parentId, inOrder(Kid.ORDER, 99));
        assertTrue(page.getContent().isEmpty(), "a page past the end must be empty");
        assertEquals(KIDS, page.getTotalElements(), "a page past the end must still report the real total");
    }

    @Test
    void aKidIsReadWithItsParentAndClassroom() {
        final KidView kid = this.kidViews.findById(this.kidIdsByName.getFirst()).orElseThrow();
        assertEquals("kid-a", kid.name());
        assertEquals(this.parentId, kid.parentId());
        assertEquals(this.classroomId, kid.classroomId());
        assertEquals(this.kidIdsByName.size(), this.kidViews.findAll(PageRequest.of(0, 5)).getTotalElements());
    }

}
