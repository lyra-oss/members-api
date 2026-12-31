package edu.lyra.members.api.school.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.school.domain.Classroom;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.School;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMember;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
abstract class ClassroomServiceFixture {

    final ClassroomMapper mapper = Mappers.getMapper(ClassroomMapper.class);

    @Mock
    ClassroomRepository   classroomRepository;
    @Mock
    SchoolRepository      schoolRepository;
    @Mock
    AdultDirectory        adultDirectory;
    @Mock
    StaffMemberRepository staffMemberRepository;
    @Mock
    ClassroomViewRepository views;
    @Mock
    SchoolViewRepository  schools;

    ClassroomPolicy policy;

    ClassroomQueryService        queries;
    ClassroomCommandService      commands;
    ClassroomStaffQueryService   staffQueries;
    ClassroomStaffCommandService staffCommands;

    @BeforeEach
    void setUp() {
        authenticateAs(UUID.randomUUID());
        this.policy = mock(ClassroomPolicy.class);
        final SchoolStaffCheck staffCheck = new SchoolStaffCheck(this.staffMemberRepository);
        //@formatter:off
        this.queries = new ClassroomQueryService(this.views, this.schools);
        this.commands = new ClassroomCommandService(this.classroomRepository, this.schoolRepository,
                                                    this.adultDirectory, staffCheck, this.mapper, this.policy);
        //@formatter:on
        this.staffQueries = new ClassroomStaffQueryService(this.views, this.adultDirectory);
        this.staffCommands = new ClassroomStaffCommandService(this.classroomRepository, this.adultDirectory, staffCheck,
                                                              this.policy);
    }

    UUID aTeacherAt(final School school) {
        final UUID teacherId = UUID.randomUUID();
        lenient().when(this.adultDirectory.lockIfTeacher(teacherId)).thenReturn(true);
        lenient().when(this.staffMemberRepository.findForShare(teacherId))
                 .thenReturn(Optional.of(StaffMember.builder().id(teacherId).school(school).build()));
        return teacherId;
    }

    static Classroom aClassroom(final School school) {
        final Classroom classroom = new Classroom();
        classroom.setCourse(3);
        classroom.setGroup("A");
        classroom.setSchool(school);
        ReflectionTestUtils.setField(classroom, "id", UUID.randomUUID());
        return classroom;
    }

    static School aSchool() {
        final School school = new School();
        school.setName("Gloria Fuertes");
        ReflectionTestUtils.setField(school, "id", UUID.randomUUID());
        return school;
    }

    @AfterEach
    void forgetTheCaller() {
        SecurityContextHolder.clearContext();
    }

}
