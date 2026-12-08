package edu.lyra.members.api.person.rest;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PersonRestConfiguration {

    @Bean
    PersonAdapter personAdapter(
            final PersonRepository personRepository,
            final StaffMemberRepository staffMemberRepository,
            final ClassroomRepository classroomRepository,
            final KidRepository kidRepository,
            final PersonMapper mapper
    ) {
        return new PersonAdapter(personRepository, staffMemberRepository, classroomRepository, kidRepository, mapper);
    }

}
