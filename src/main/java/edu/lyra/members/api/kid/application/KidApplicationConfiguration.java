package edu.lyra.members.api.kid.application;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.ClassroomDirectory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
    KidPolicy kidPolicy(final AdultDirectory adultDirectory, final ClassroomDirectory classroomDirectory) {
        return new KidPolicy(adultDirectory, classroomDirectory);
    }

    @Bean
    KidService kidService(
            final KidRepository kidRepository,
            final AdultDirectory adultDirectory,
            final ClassroomDirectory classroomDirectory,
            final KidMapper mapper,
            final KidPolicy policy
    ) {
        return new KidService(kidRepository, adultDirectory, classroomDirectory, mapper, policy);
    }

    @Bean
    KidAssociationsService kidAssociationsService(
            final KidRepository kidRepository,
            final AdultDirectory adultDirectory,
            final ClassroomDirectory classroomDirectory,
            final KidMapper mapper,
            final KidPolicy policy
    ) {
        return new KidAssociationsService(kidRepository, adultDirectory, classroomDirectory, mapper, policy);
    }

}
