package edu.lyra.members.api.school.application;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.school.ClassroomDeletionGuard;
import edu.lyra.members.api.school.ClassroomDirectory;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ClassroomApplicationConfiguration {

    @Bean
    ClassroomDirectory classroomDirectory(final ClassroomRepository classroomRepository) {
        return new RepositoryClassroomDirectory(classroomRepository);
    }

    @Bean
    ClassroomPolicy classroomPolicy(final ObjectProvider<ClassroomDeletionGuard> deletionGuards) {
        return new ClassroomPolicy(deletionGuards.orderedStream().toList());
    }

    @Bean
    SchoolStaffCheck schoolStaffCheck(final StaffMemberRepository staffMemberRepository) {
        return new SchoolStaffCheck(staffMemberRepository);
    }

    @Bean
    ClassroomService classroomService(
            final ClassroomRepository classroomRepository,
            final SchoolRepository schoolRepository,
            final AdultDirectory adultDirectory,
            final SchoolStaffCheck staffCheck,
            final ClassroomMapper mapper,
            final ClassroomPolicy policy
    ) {
        return new ClassroomService(classroomRepository, schoolRepository, adultDirectory, staffCheck, mapper, policy);
    }

    @Bean
    ClassroomStaffService classroomStaffService(
            final ClassroomRepository classroomRepository,
            final AdultDirectory adultDirectory,
            final SchoolStaffCheck staffCheck,
            final ClassroomPolicy policy
    ) {
        return new ClassroomStaffService(classroomRepository, adultDirectory, staffCheck, policy);
    }

}
