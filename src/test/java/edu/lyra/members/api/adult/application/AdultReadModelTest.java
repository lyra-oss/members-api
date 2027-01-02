package edu.lyra.members.api.adult.application;

import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.config.jpa.FixedAuditorConfiguration;
import edu.lyra.members.api.config.jpa.PaginationFixture;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the queries of adults select, and that their pages cost one query plus its count. */
@DataJpaTest(properties = { "spring.jpa.properties.hibernate.generate_statistics=true" })
@Import(FixedAuditorConfiguration.class)
@Tag("spring")
class AdultReadModelTest
        extends PaginationFixture {

    @Autowired
    private AdultViewRepository adultViews;

    @Test
    void parentsArePagedAtAConstantCost() {
        assertPaging("parents", this.parentIds,
                     page -> this.adultViews.findParents(inOrder(Adult.ORDER, page)), AdultView::id);
    }

    @Test
    void aClassroomsTeachingStaffIsPagedByName() {
        final Set<UUID> staff = Set.copyOf(this.classroomStaffIds);
        assertPaging("a classroom's teaching staff", this.classroomStaffIds,
                     page -> this.adultViews.findTeachersByIdIn(staff, inOrder(Adult.ORDER, page)),
                     AdultView::id);
    }

    @Test
    void aSchoolsTeachersArePagedByName() {
        final Set<UUID> staff = this.staffMemberRepository.findTeacherIdsBySchoolId(this.schoolId);
        assertPaging("a school's teachers", this.schoolTeacherIds,
                     page -> this.adultViews.findTeachersByIdIn(staff, inOrder(Adult.ORDER, page)),
                     AdultView::id);
    }

    @Test
    void allTeachersArePagedByName() {
        assertPaging("teachers", this.schoolTeacherIds,
                     page -> this.adultViews.findTeachers(inOrder(Adult.ORDER, page)), AdultView::id);
    }

    @Test
    void anAdultIsReadByIdUnderTheRolesTheyHold() {
        assertTrue(this.adultViews.findById(this.parentId).isPresent());
        assertTrue(this.adultViews.findParentById(this.parentId).isPresent());
        assertTrue(this.adultViews.findTeacherById(this.parentId).isEmpty());
        assertTrue(this.adultViews.findTeacherById(this.tutorId).isPresent());
        assertTrue(this.adultViews.findParentById(this.tutorId).isEmpty());
        assertTrue(this.adultViews.existsByIdAndTeacherTrue(this.tutorId));
        assertFalse(this.adultViews.existsByIdAndTeacherTrue(this.parentId));
    }

    @Test
    void onlyTheTeachersAmongTheGivenAdultsAreSummarized() {
        assertEquals(Set.of(this.tutorId), Set.copyOf(
                this.adultViews.findTeacherSummaries(Set.of(this.tutorId, this.parentId), PageRequest.of(0, 5))
                               .map(AdultSummary::id).getContent()));
    }

}
