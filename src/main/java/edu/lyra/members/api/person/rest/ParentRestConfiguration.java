package edu.lyra.members.api.person.rest;

import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ParentRestConfiguration {

    @Bean
    ParentPolicy parentPolicy(final KidRepository kidRepository) {
        return new ParentPolicy(kidRepository);
    }

    @Bean
    ParentAdapter parentAdapter(
            final PersonRepository personRepository,
            final KidRepository kidRepository,
            final ParentMapper mapper,
            final ParentPolicy policy
    ) {
        return new ParentAdapter(personRepository, kidRepository, mapper, policy);
    }

}
