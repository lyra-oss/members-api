package edu.lyra.members.api.school.application;

import java.util.UUID;

import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static java.util.UUID.randomUUID;
import static org.instancio.Instancio.of;

@ExtendWith(MockitoExtension.class)
abstract class SchoolPolicyFixture {

    @Mock
    ClassroomRepository   classroomRepository;
    @Mock
    StaffMemberRepository staffMemberRepository;

    SchoolPolicy policy;

    @BeforeEach
    void setUp() {
        this.policy = new SchoolPolicy(this.classroomRepository, this.staffMemberRepository);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    static School aSchool() {
        return of(School.class).create();
    }

    static StaffMember aStaffMemberAt(final UUID schoolId, final UUID teacherId) {
        return StaffMember.builder().id(teacherId).school(aSchoolWithId(schoolId)).build();
    }

    static School aSchoolWithId(final UUID schoolId) {
        final School school = new School();
        ReflectionTestUtils.setField(school, "id", schoolId);
        return school;
    }

    static School aSchoolDirectedBy(final UUID directorId) {
        final School school = aSchoolWithId(randomUUID());
        school.setDirectorId(directorId);
        return school;
    }

}
