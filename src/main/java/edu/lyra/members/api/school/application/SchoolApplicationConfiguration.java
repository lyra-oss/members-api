package edu.lyra.members.api.school.application;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.adult.TeacherScope;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// The native image keeps no field for validation to read unless asked to: a command would pass unchecked.
@RegisterReflectionForBinding(SchoolCommand.class)
@Configuration
class SchoolApplicationConfiguration {

    @Bean
    SchoolPolicy schoolPolicy(
            final ClassroomRepository classroomRepository,
            final StaffMemberRepository staffMemberRepository
    ) {
        return new SchoolPolicy(classroomRepository, staffMemberRepository);
    }

    @Bean
    SchoolQueryService schoolQueryService(
            final SchoolRepository repository,
            final StaffMemberRepository staffMemberRepository,
            final ClassroomRepository classroomRepository,
            final SchoolMapper mapper
    ) {
        return new SchoolQueryService(repository, staffMemberRepository, classroomRepository, mapper);
    }

    @Bean
    SchoolCommandService schoolCommandService(
            final SchoolRepository repository,
            final SchoolMapper mapper,
            final SchoolPolicy policy
    ) {
        return new SchoolCommandService(repository, mapper, policy);
    }

    @Bean
    SchoolStaffQueryService schoolStaffQueryService(
            final SchoolRepository repository,
            final StaffMemberRepository staffMemberRepository,
            final AdultDirectory adultDirectory
    ) {
        return new SchoolStaffQueryService(repository, staffMemberRepository, adultDirectory);
    }

    @Bean
    SchoolStaffCommandService schoolStaffCommandService(
            final SchoolRepository repository,
            final StaffMemberRepository staffMemberRepository,
            final AdultDirectory adultDirectory,
            final SchoolPolicy policy
    ) {
        return new SchoolStaffCommandService(repository, staffMemberRepository, adultDirectory, policy);
    }

    @Bean
    TeacherScope teacherScope(final StaffMemberRepository staffMemberRepository) {
        return new SchoolTeacherScope(staffMemberRepository);
    }

    @Bean
    TeacherRoleGuard teacherRoleGuard(
            final ClassroomRepository classroomRepository,
            final StaffMemberRepository staffMemberRepository
    ) {
        return new TeacherRoleGuard(classroomRepository, staffMemberRepository);
    }

}
