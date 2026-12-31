package edu.lyra.members.api.kid.application;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.ClassroomDirectory;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// The native image keeps no field for validation to read unless asked to: a command would pass unchecked.
@RegisterReflectionForBinding({ CreateKidCommand.class, UpdateKidCommand.class })
@Configuration
class KidApplicationConfiguration {

    @Bean
    ParentRoleGuard parentRoleGuard(final KidRepository kidRepository) {
        return new ParentRoleGuard(kidRepository);
    }

    @Bean
    EnrolledKidsGuard enrolledKidsGuard(final KidRepository kidRepository) {
        return new EnrolledKidsGuard(kidRepository);
    }

    @Bean
    KidRoles kidRoles(final ClassroomDirectory classroomDirectory) {
        return new KidRoles(classroomDirectory);
    }

    @Bean
    KidAssociationsPolicy kidAssociationsPolicy(final KidRoles roles) {
        return new KidAssociationsPolicy(roles);
    }

    @Bean
    KidPolicy kidPolicy(
            final AdultDirectory adultDirectory,
            final KidRoles roles,
            final KidAssociationsPolicy associations
    ) {
        return new KidPolicy(adultDirectory, roles, associations);
    }

    @Bean
    KidQueryService kidQueryService(
            final KidRepository kidRepository,
            final KidMapper mapper,
            final KidPolicy policy
    ) {
        return new KidQueryService(kidRepository, mapper, policy);
    }

    @Bean
    KidCommandService kidCommandService(
            final KidRepository kidRepository,
            final AdultDirectory adultDirectory,
            final ClassroomDirectory classroomDirectory,
            final KidMapper mapper,
            final KidPolicy policy
    ) {
        return new KidCommandService(kidRepository, adultDirectory, classroomDirectory, mapper, policy);
    }

    @Bean
    KidAssociationsQueryService kidAssociationsQueryService(
            final KidRepository kidRepository,
            final AdultDirectory adultDirectory,
            final ClassroomDirectory classroomDirectory,
            final KidMapper mapper,
            final KidAssociationsPolicy policy
    ) {
        return new KidAssociationsQueryService(kidRepository, adultDirectory, classroomDirectory, mapper, policy);
    }

    @Bean
    KidAssociationsCommandService kidAssociationsCommandService(
            final KidRepository kidRepository,
            final AdultDirectory adultDirectory,
            final ClassroomDirectory classroomDirectory,
            final KidAssociationsPolicy policy
    ) {
        return new KidAssociationsCommandService(kidRepository, adultDirectory, classroomDirectory, policy);
    }

}
