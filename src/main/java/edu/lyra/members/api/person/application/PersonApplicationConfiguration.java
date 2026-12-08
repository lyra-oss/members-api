package edu.lyra.members.api.person.application;

import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.person.RoleRevocationGuard;
import edu.lyra.members.api.person.domain.PersonRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PersonApplicationConfiguration {

    @Bean
    PersonDirectory personDirectory(final PersonRepository personRepository, final PersonMapper mapper) {
        return new RepositoryPersonDirectory(personRepository, mapper);
    }

    @Bean
    RoleRevocation roleRevocation(final ObjectProvider<RoleRevocationGuard> guards) {
        return new RoleRevocation(guards.orderedStream().toList());
    }

    @Bean
    PersonPolicy personPolicy() {
        return new PersonPolicy();
    }

    @Bean
    PersonService personService(
            final PersonRepository personRepository,
            final PersonMapper mapper,
            final RoleRevocation roleRevocation,
            final PersonPolicy policy
    ) {
        return new PersonService(personRepository, mapper, roleRevocation, policy);
    }

    @Bean
    ParentPolicy parentPolicy(final RoleRevocation roleRevocation) {
        return new ParentPolicy(roleRevocation);
    }

    @Bean
    ParentService parentService(
            final PersonRepository personRepository,
            final PersonMapper mapper,
            final ParentPolicy policy
    ) {
        return new ParentService(personRepository, mapper, policy);
    }

    @Bean
    TeacherPolicy teacherPolicy(final RoleRevocation roleRevocation) {
        return new TeacherPolicy(roleRevocation);
    }

    @Bean
    TeacherService teacherService(
            final PersonRepository personRepository,
            final PersonMapper mapper,
            final TeacherPolicy policy
    ) {
        return new TeacherService(personRepository, mapper, policy);
    }

}
