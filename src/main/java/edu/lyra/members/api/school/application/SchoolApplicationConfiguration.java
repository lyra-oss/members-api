package edu.lyra.members.api.school.application;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
    SchoolService schoolService(
            final SchoolRepository repository,
            final StaffMemberRepository staffMemberRepository,
            final ClassroomRepository classroomRepository,
            final SchoolMapper mapper,
            final SchoolPolicy policy
    ) {
        return new SchoolService(repository, staffMemberRepository, classroomRepository, mapper, policy);
    }

    @Bean
    SchoolStaffService schoolStaffService(
            final SchoolRepository repository,
            final StaffMemberRepository staffMemberRepository,
            final AdultDirectory adultDirectory,
            final SchoolPolicy policy
    ) {
        return new SchoolStaffService(repository, staffMemberRepository, adultDirectory, policy);
    }

    @Bean
    TeacherRoleGuard teacherRoleGuard(
            final ClassroomRepository classroomRepository,
            final StaffMemberRepository staffMemberRepository
    ) {
        return new TeacherRoleGuard(classroomRepository, staffMemberRepository);
    }

}
