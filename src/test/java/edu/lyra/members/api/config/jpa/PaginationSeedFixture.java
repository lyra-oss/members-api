package edu.lyra.members.api.config.jpa;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

import static java.util.Comparator.comparing;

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
public abstract class PaginationSeedFixture {

    protected static final int PAGE_SIZE = 2;

    protected static final int KIDS = 5;

    protected static final int STAFF_TEACHERS = 3;

    /** The order every role listing promises: the rendered name, then surname, then the id that makes it total. */
    protected static final Comparator<Adult> BY_RENDERED_NAME =
            comparing(Adult::getName).thenComparing(Adult::getSurname).thenComparing(Adult::getId);

    @Autowired
    protected TestEntityManager entityManager;

    @Autowired
    protected EntityManager em;

    @Autowired
    protected KidRepository kidRepository;

    @Autowired
    protected AdultRepository adultRepository;

    @Autowired
    protected StaffMemberRepository staffMemberRepository;

    @Autowired
    protected ClassroomRepository classroomRepository;

    protected UUID schoolId;

    protected UUID classroomId;

    protected UUID tutorId;

    protected UUID staffTeacherId;

    protected UUID parentId;

    protected List<UUID> kidIdsByName;

    protected List<UUID> parentIds;

    protected List<UUID> classroomStaffIds;

    protected List<UUID> schoolTeacherIds;

    @BeforeEach
    void seed() {
        final School school = new School();
        school.setName("Gloria Fuertes");
        this.entityManager.persist(school);
        this.schoolId = school.getId();

        final Adult tutor = this.aStaffTeacher("zz-tutor", school);
        this.tutorId = tutor.getId();

        final Classroom classroom = new Classroom();
        classroom.setCourse(1);
        classroom.setGroup("A");
        classroom.setSchool(school);
        classroom.setTutorId(tutor.getId());

        // The tutor is deliberately not on the teaching staff, so that both ways of being in a classroom are covered.
        // Named backwards so that seeding order is not name order: the listings are sorted by the adult's name, so
        // a fixture that recorded insertion order would pass whether or not the query ordered anything.
        final List<Adult> staffTeachers = new ArrayList<>();
        for(int i = 0; i < STAFF_TEACHERS; i++) {
            final Adult staff = this.aStaffTeacher("staff-" + (char) ('c' - i), school);
            classroom.getTeacherIds().add(staff.getId());
            staffTeachers.add(staff);
            this.staffTeacherId = staff.getId();
        }
        this.classroomStaffIds = staffTeachers.stream().sorted(BY_RENDERED_NAME).map(Adult::getId).toList();
        this.schoolTeacherIds =
                Stream.concat(Stream.of(tutor), staffTeachers.stream()).sorted(BY_RENDERED_NAME).map(Adult::getId)
                      .toList();
        this.entityManager.persist(classroom);
        this.classroomId = classroom.getId();

        // Two further classrooms at the same school, so the school's classrooms are worth paging.
        for(int i = 0; i < 2; i++) {
            final Classroom other = new Classroom();
            other.setCourse(2 + i);
            other.setGroup("A");
            other.setSchool(school);
            this.entityManager.persist(other);
        }

        final Adult parent = aParent("parent");
        this.entityManager.persist(parent);
        this.parentId = parent.getId();

        // Named so that seeding order is not name order: the listing is sorted by the adult's name, so a fixture
        // that simply recorded insertion order would pass whether or not the query ordered anything.
        final List<Adult> parents = new ArrayList<>(List.of(parent));
        for(int i = 0; i < 2; i++) {
            final Adult other = aParent("aardvark-parent-" + i);
            this.entityManager.persist(other);
            parents.add(other);
        }
        this.parentIds = parents.stream().sorted(BY_RENDERED_NAME).map(Adult::getId).toList();

        // Names are seeded in ascending order so the list doubles as the expected order for the sorted query.
        this.kidIdsByName = new ArrayList<>();
        for(int i = 0; i < KIDS; i++) {
            final Kid kid = new Kid();
            kid.setName("kid-" + (char) ('a' + i));
            kid.setSurname("Cristóbal");
            kid.setBirthdate(LocalDate.of(2015, 1, 1).plusDays(i));
            kid.setParentId(parent.getId());
            kid.setClassroomId(classroom.getId());
            this.entityManager.persist(kid);
            this.kidIdsByName.add(kid.getId());
        }

        this.entityManager.flush();
        this.entityManager.clear();
    }

    protected Adult aStaffTeacher(final String slug, final School school) {
        final Adult teacher = Adult.builder().id(UUID.randomUUID()).name(slug).surname(slug)
                                     .mail(slug + "@example.com").teacher(true).build();
        this.entityManager.persist(teacher);
        this.entityManager.persist(StaffMember.builder().id(teacher.getId()).school(school).build());
        return teacher;
    }

    protected static Adult aParent(final String slug) {
        return Adult.builder().id(UUID.randomUUID()).name(slug).surname(slug).mail(slug + "@example.com").parent(true)
                     .build();
    }

}
