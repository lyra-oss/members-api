package edu.lyra.members.api.config.jpa;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.school.domain.Classroom;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
class PaginationTeachersTest
        extends PaginationFixture {

    @Test
    void theTutorAndTheStaffCountAsTeachingTheClassroomHoweverManyTheyAre() {
        assertTrue(this.classroomRepository.isTaughtOrTutoredBy(this.classroomId, this.tutorId));
        assertTrue(this.classroomRepository.isTaughtOrTutoredBy(this.classroomId, this.staffTeacherId));
        assertFalse(this.classroomRepository.isTaughtOrTutoredBy(this.classroomId, this.parentId));
        assertFalse(this.classroomRepository.isTaughtOrTutoredBy(this.parentId, this.tutorId));
    }

    @Test
    void aTeacherHasTheClassroomsTheyTutorAndTheOnesTheyTeach() {
        final Set<UUID> theirs = Set.of(this.classroomId);
        assertEquals(theirs, this.classroomRepository.findIdsTaughtOrTutoredBy(this.tutorId));
        assertEquals(theirs, this.classroomRepository.findIdsTaughtOrTutoredBy(this.staffTeacherId));
        assertEquals(Set.of(), this.classroomRepository.findIdsTaughtOrTutoredBy(this.parentId));
    }

    @Test
    void aClassroomsTeachingStaffIsPagedByName() {
        final Set<UUID> staff = Set.copyOf(this.classroomStaffIds);
        assertPaging("a classroom's teaching staff", this.classroomStaffIds,
                     page -> this.adultRepository.findByTeacherTrueAndIdIn(staff, inOrder(Adult.ORDER, page)),
                     Adult::getId);
    }

    @Test
    void aSchoolsTeachersArePagedByName() {
        final Set<UUID> staff = this.staffMemberRepository.findTeacherIdsBySchoolId(this.schoolId);
        assertPaging("a school's teachers", this.schoolTeacherIds,
                     page -> this.adultRepository.findByTeacherTrueAndIdIn(staff, inOrder(Adult.ORDER, page)),
                     Adult::getId);
    }

    @Test
    void allTeachersArePagedByName() {
        assertPaging("teachers", this.schoolTeacherIds,
                     page -> this.adultRepository.findByTeacherTrue(inOrder(Adult.ORDER, page)), Adult::getId);
    }

    @Test
    void aSchoolsClassroomsArePagedAtAConstantCost() {
        final List<UUID> classrooms =
                this.classroomRepository.findBySchoolId(this.schoolId, Classroom.ORDER.of(PageRequest.of(0, 10)))
                                        .map(Classroom::getId).getContent();
        this.entityManager.clear();
        assertPaging("a school's classrooms", classrooms,
                     page -> this.classroomRepository.findBySchoolId(this.schoolId, inOrder(Classroom.ORDER, page)),
                     Classroom::getId);
    }

}
