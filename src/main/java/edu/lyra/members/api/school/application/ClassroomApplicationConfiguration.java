package edu.lyra.members.api.school.application;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.school.ClassroomDeletionGuard;
import edu.lyra.members.api.school.ClassroomDirectory;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// The native image keeps no field for validation to read unless asked to: a command would pass unchecked.
@RegisterReflectionForBinding({ CreateClassroomCommand.class, UpdateClassroomCommand.class })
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
    ClassroomQueryService classroomQueryService(
            final ClassroomRepository classroomRepository,
            final SchoolRepository schoolRepository,
            final ClassroomMapper mapper
    ) {
        return new ClassroomQueryService(classroomRepository, schoolRepository, mapper);
    }

    @Bean
    ClassroomCommandService classroomCommandService(
            final ClassroomRepository classroomRepository,
            final SchoolRepository schoolRepository,
            final AdultDirectory adultDirectory,
            final SchoolStaffCheck staffCheck,
            final ClassroomMapper mapper,
            final ClassroomPolicy policy
    ) {
        return new ClassroomCommandService(classroomRepository, schoolRepository, adultDirectory, staffCheck, mapper,
                                           policy);
    }

    @Bean
    ClassroomStaffQueryService classroomStaffQueryService(
            final ClassroomRepository classroomRepository,
            final AdultDirectory adultDirectory
    ) {
        return new ClassroomStaffQueryService(classroomRepository, adultDirectory);
    }

    @Bean
    ClassroomStaffCommandService classroomStaffCommandService(
            final ClassroomRepository classroomRepository,
            final AdultDirectory adultDirectory,
            final SchoolStaffCheck staffCheck,
            final ClassroomPolicy policy
    ) {
        return new ClassroomStaffCommandService(classroomRepository, adultDirectory, staffCheck, policy);
    }

}
