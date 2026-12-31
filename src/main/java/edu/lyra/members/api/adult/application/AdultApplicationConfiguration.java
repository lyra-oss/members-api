package edu.lyra.members.api.adult.application;

import java.util.Set;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.adult.RoleRevocationGuard;
import edu.lyra.members.api.adult.TeacherScope;
import edu.lyra.members.api.adult.domain.AdultRepository;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// The native image keeps no field for validation to read unless asked to: a command would pass unchecked.
@RegisterReflectionForBinding({ RegisterAdultCommand.class, UpdateAdultCommand.class })
@Configuration
class AdultApplicationConfiguration {

    @Bean
    AdultDirectory adultDirectory(final AdultRepository adultRepository, final AdultMapper mapper) {
        return new RepositoryAdultDirectory(adultRepository, mapper);
    }

    @Bean
    RoleRevocation roleRevocation(final ObjectProvider<RoleRevocationGuard> guards) {
        return new RoleRevocation(guards.orderedStream().toList());
    }

    @Bean
    AdultPolicy adultPolicy() {
        return new AdultPolicy();
    }

    @Bean
    AdultQueryService adultQueryService(
            final AdultRepository adultRepository,
            final AdultMapper mapper,
            final AdultPolicy policy
    ) {
        return new AdultQueryService(adultRepository, mapper, policy);
    }

    @Bean
    AdultCommandService adultCommandService(
            final AdultRepository adultRepository,
            final RoleRevocation roleRevocation,
            final AdultPolicy policy
    ) {
        return new AdultCommandService(adultRepository, roleRevocation, policy);
    }

    @Bean
    ParentPolicy parentPolicy(final RoleRevocation roleRevocation) {
        return new ParentPolicy(roleRevocation);
    }

    @Bean
    ParentQueryService parentQueryService(
            final AdultRepository adultRepository,
            final AdultMapper mapper,
            final ParentPolicy policy
    ) {
        return new ParentQueryService(adultRepository, mapper, policy);
    }

    @Bean
    ParentCommandService parentCommandService(
            final AdultRepository adultRepository,
            final AdultMapper mapper,
            final ParentPolicy policy
    ) {
        return new ParentCommandService(adultRepository, mapper, policy);
    }

    @Bean
    TeacherPolicy teacherPolicy(final RoleRevocation roleRevocation) {
        return new TeacherPolicy(roleRevocation);
    }

    @Bean
    TeacherQueryService teacherQueryService(
            final AdultRepository adultRepository,
            final AdultMapper mapper,
            final ObjectProvider<TeacherScope> scope
    ) {
        return new TeacherQueryService(adultRepository, mapper, scope.getIfAvailable(() -> Set::of));
    }

    @Bean
    TeacherCommandService teacherCommandService(
            final AdultRepository adultRepository,
            final AdultMapper mapper,
            final TeacherPolicy policy
    ) {
        return new TeacherCommandService(adultRepository, mapper, policy);
    }

}
