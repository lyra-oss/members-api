package edu.lyra.members.api.performance;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import org.springframework.boot.test.context.TestComponent;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.cucumber.TestSecurityContext;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import lombok.RequiredArgsConstructor;

/**
 * Stores a school where every endpoint has something to act on: at least two of whatever a list returns, so that a
 * query for each row would be counted, and records that nothing else refers to, for the deletions.
 */
@TestComponent
@RequiredArgsConstructor
class StatementCountSeed {

    private final SchoolRepository      schools;
    private final ClassroomRepository   classrooms;
    private final StaffMemberRepository staff;
    private final AdultRepository       adults;
    private final KidRepository         kids;

    /** The new records' ids, by the name that a path or a body of the budgets gives them. */
    Map<String, UUID> store() {
        return TestSecurityContext.runAuthenticated(() -> {
            final School school = this.school();
            final List<UUID> teachers = IntStream.range(0, 4).mapToObj(i -> this.adult(false)).toList();
            teachers.forEach(id -> this.staff.save(StaffMember.builder().id(id).school(school).build()));
            school.setDirectorId(teachers.getFirst());
            this.schools.save(school);
            final UUID parent = this.adult(true);
            final UUID classroom = this.classroom(school, "A", teachers.subList(0, 3));
            final List<UUID> children =
                    IntStream.range(0, 3).mapToObj(i -> this.kid("Leo " + i, parent, classroom)).toList();
            return Map.of(
                    "school", school.getId(), "emptySchool", this.school().getId(),
                    "classroom", classroom, "emptyClassroom", this.classroom(school, "B", List.of()),
                    "teacher", teachers.get(2), "freeStaff", teachers.getLast(), "newcomer", this.adult(false),
                    "parent", parent, "childless", this.adult(true), "kid", children.getFirst());
        });
    }

    private School school() {
        final School school = new School();
        school.setName("School " + UUID.randomUUID());
        return this.schools.save(school);
    }

    private UUID adult(final boolean parent) {
        final UUID id = UUID.randomUUID();
        return this.adults.save(Adult.builder().id(id).name("Ana").surname("Gil").mail(id + "@example.com")
                                     .parent(parent).teacher(! parent).build()).getId();
    }

    private UUID classroom(final School school, final String group, final List<UUID> teachers) {
        final Classroom classroom = new Classroom();
        classroom.setCourse(1);
        classroom.setGroup(group);
        classroom.setSchool(school);
        if(! teachers.isEmpty()) {
            classroom.setTutorId(teachers.getLast());
            classroom.getTeacherIds().addAll(teachers);
        }
        return this.classrooms.save(classroom).getId();
    }

    private UUID kid(final String name, final UUID parent, final UUID classroom) {
        final Kid kid = new Kid();
        kid.setName(name);
        kid.setSurname("Gil");
        kid.setBirthdate(LocalDate.of(2019, 1, 1));
        kid.setParentId(parent);
        kid.setClassroomId(classroom);
        return this.kids.save(kid).getId();
    }

}
