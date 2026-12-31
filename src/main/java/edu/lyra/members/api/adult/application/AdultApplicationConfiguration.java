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
    AdultService adultService(
            final AdultRepository adultRepository,
            final AdultMapper mapper,
            final RoleRevocation roleRevocation,
            final AdultPolicy policy
    ) {
        return new AdultService(adultRepository, mapper, roleRevocation, policy);
    }

    @Bean
    ParentPolicy parentPolicy(final RoleRevocation roleRevocation) {
        return new ParentPolicy(roleRevocation);
    }

    @Bean
    ParentService parentService(
            final AdultRepository adultRepository,
            final AdultMapper mapper,
            final ParentPolicy policy
    ) {
        return new ParentService(adultRepository, mapper, policy);
    }

    @Bean
    TeacherPolicy teacherPolicy(final RoleRevocation roleRevocation) {
        return new TeacherPolicy(roleRevocation);
    }

    @Bean
    TeacherService teacherService(
            final AdultRepository adultRepository,
            final AdultMapper mapper,
            final TeacherPolicy policy,
            final ObjectProvider<TeacherScope> scope
    ) {
        return new TeacherService(adultRepository, mapper, policy, scope.getIfAvailable(() -> Set::of));
    }

}
