package edu.lyra.members.api.kid.application;

import java.util.List;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class KidApplicationConfiguration {

    @Bean
    KidPolicy kidPolicy(final PersonRepository personRepository) {
        return new KidPolicy(personRepository);
    }

    @Bean
    KidService kidService(
            final KidRepository kidRepository,
            final PersonRepository personRepository,
            final ClassroomRepository classroomRepository,
            final KidVisibilityStrategyResolver visibilityResolver,
            final KidMapper mapper,
            final KidPolicy policy
    ) {
        return new KidService(kidRepository, personRepository, classroomRepository, visibilityResolver, mapper, policy);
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
    TeacherKidVisibilityStrategy teacherKidVisibilityStrategy(final KidRepository kidRepository) {
        return new TeacherKidVisibilityStrategy(kidRepository);
    }

}
