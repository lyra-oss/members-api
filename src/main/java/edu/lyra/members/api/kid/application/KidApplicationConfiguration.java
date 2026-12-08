package edu.lyra.members.api.kid.application;

import java.util.List;

import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.PersonDirectory;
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
    KidPolicy kidPolicy(final PersonDirectory personDirectory, final ClassroomDirectory classroomDirectory) {
        return new KidPolicy(personDirectory, classroomDirectory);
    }

    @Bean
    KidService kidService(
            final KidRepository kidRepository,
            final PersonDirectory personDirectory,
            final ClassroomDirectory classroomDirectory,
            final KidVisibilityStrategyResolver visibilityResolver,
            final KidMapper mapper,
            final KidPolicy policy
    ) {
        //@formatter:off
        return new KidService(kidRepository, personDirectory, classroomDirectory, visibilityResolver, mapper, policy);
        //@formatter:on
    }

    @Bean
    KidVisibilityStrategyResolver kidVisibilityStrategyResolver(
            final AdminKidVisibilityStrategy adminStrategy,
            final ParentKidVisibilityStrategy parentStrategy,
            final TeacherKidVisibilityStrategy teacherStrategy
    ) {
        return new KidVisibilityStrategyResolver(List.of(adminStrategy, parentStrategy, teacherStrategy));
    }

    @Bean
    AdminKidVisibilityStrategy adminKidVisibilityStrategy(final KidRepository kidRepository) {
        return new AdminKidVisibilityStrategy(kidRepository);
    }

    @Bean
    ParentKidVisibilityStrategy parentKidVisibilityStrategy(final KidRepository kidRepository) {
        return new ParentKidVisibilityStrategy(kidRepository);
    }

    @Bean
    TeacherKidVisibilityStrategy teacherKidVisibilityStrategy(
            final KidRepository kidRepository,
            final ClassroomDirectory classroomDirectory
    ) {
        return new TeacherKidVisibilityStrategy(kidRepository, classroomDirectory);
    }

}
