package edu.lyra.members.api.person.rest;

import edu.lyra.members.api.person.application.PersonView;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.PagedResourcesAssembler;

@Configuration
class PersonRestConfiguration {

    @Bean
    PersonAdapter personAdapter(
            final PersonRestMapper mapper,
            final PagedResourcesAssembler<PersonView> pagedAssembler
    ) {
        return new PersonAdapter(mapper, pagedAssembler);
    }

    @Bean
    ParentAdapter parentAdapter(
            final PersonRestMapper mapper,
            final PagedResourcesAssembler<PersonView> pagedAssembler
    ) {
        return new ParentAdapter(mapper, pagedAssembler);
    }

    @Bean
    TeacherAdapter teacherAdapter(
            final PersonRestMapper mapper,
            final PagedResourcesAssembler<PersonView> pagedAssembler
    ) {
        return new TeacherAdapter(mapper, pagedAssembler);
    }

}
