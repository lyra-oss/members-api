package edu.lyra.members.api.school.application;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import edu.lyra.members.api.config.jpa.FixedAuditorConfiguration;
import edu.lyra.members.api.config.jpa.PaginationFixture;
import edu.lyra.members.api.school.domain.Classroom;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the queries of schools and classrooms select: only the database can tell what each filters. */
@DataJpaTest(properties = { "spring.jpa.properties.hibernate.generate_statistics=true" })
@Import(FixedAuditorConfiguration.class)
@Tag("spring")
class SchoolReadModelTest
        extends PaginationFixture {

    @Autowired
    private SchoolViewRepository schoolViews;

    @Autowired
    private ClassroomViewRepository classroomViews;

    @Test
    void aSchoolsClassroomsArePagedAtAConstantCost() {
        final List<UUID> classrooms =
                this.classroomViews.findViewsBySchoolId(this.schoolId, Classroom.ORDER.of(PageRequest.of(0, 10)))
                                        .map(ClassroomView::id).getContent();
        this.entityManager.clear();
        assertPaging("a school's classrooms", classrooms,
                     page -> this.classroomViews.findViewsBySchoolId(this.schoolId, inOrder(Classroom.ORDER, page)),
                     ClassroomView::id);
    }

    @Test
    void aSchoolIsReadFromItselfItsTeacherOrItsClassroom() {
        final Optional<SchoolView> school = this.schoolViews.findById(this.schoolId);
        assertEquals("Gloria Fuertes", school.orElseThrow().name());
        assertEquals(school, this.schoolViews.findByTeacherId(this.tutorId));
        assertEquals(school, this.schoolViews.findByClassroomId(this.classroomId));
        assertTrue(this.schoolViews.findByTeacherId(this.parentId).isEmpty());
        assertEquals(1, this.schoolViews.findPageById(this.schoolId, PageRequest.of(0, 5)).getTotalElements());
        assertEquals(1, this.schoolViews.findAll(PageRequest.of(0, 5)).getTotalElements());
        assertTrue(this.schoolViews.existsById(this.schoolId));
        assertFalse(this.schoolViews.existsById(this.parentId));
        assertEquals(Set.copyOf(this.schoolTeacherIds), this.schoolViews.findTeacherIds(this.schoolId));
    }

    @Test
    void aClassroomIsReadWithinItsOwnSchoolAlone() {
        assertTrue(this.classroomViews.findViewById(this.classroomId).isPresent());
        assertTrue(this.classroomViews.findViewByIdAndSchoolId(this.classroomId, this.schoolId).isPresent());
        assertTrue(this.classroomViews.findViewByIdAndSchoolId(this.classroomId, UUID.randomUUID()).isEmpty());
        assertEquals(Optional.of(this.schoolId), this.classroomViews.findSchoolId(this.classroomId));
        assertEquals(Set.copyOf(this.classroomStaffIds), this.classroomViews.findTeacherIds(this.classroomId));
        assertEquals(3, this.classroomViews.findViewsBy(PageRequest.of(0, 5)).getTotalElements());
    }

}
