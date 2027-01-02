package edu.lyra.members.api.adult.application;

import java.util.Set;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.adult.AdultSummary;
import edu.lyra.members.api.adult.RoleRevocationGuard;
import edu.lyra.members.api.adult.TeacherScope;
import edu.lyra.members.api.adult.domain.AdultRepository;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// The native image keeps no field for validation to read unless asked to: a command would pass unchecked.
@RegisterReflectionForBinding({ RegisterAdultCommand.class, UpdateAdultCommand.class,
        AdultView.class, AdultSummary.class })
@Configuration
class AdultApplicationConfiguration {

    @Bean
    AdultDirectory adultDirectory(
            final AdultRepository adultRepository,
            final AdultViewRepository views,
            final TeacherMailVisibility mails
    ) {
        return new RepositoryAdultDirectory(adultRepository, views, mails);
    }

    @Bean
    TeacherMailVisibility teacherMailVisibility(final AdultViewRepository views) {
        return new TeacherMailVisibility(views);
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
    AdultQueryService adultQueryService(final AdultViewRepository views, final AdultPolicy policy) {
        return new AdultQueryService(views, policy);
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
    ParentQueryService parentQueryService(final AdultViewRepository views, final ParentPolicy policy) {
        return new ParentQueryService(views, policy);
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
            final AdultViewRepository views,
            final ObjectProvider<TeacherScope> scope,
            final TeacherMailVisibility mails
    ) {
        return new TeacherQueryService(views, scope.getIfAvailable(() -> Set::of), mails);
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
