package edu.lyra.members.api.school.application;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class SchoolApplicationConfiguration {

    @Bean
    SchoolPolicy schoolPolicy(
            final ClassroomRepository classroomRepository,
            final StaffMemberRepository staffMemberRepository
    ) {
        return new SchoolPolicy(classroomRepository, staffMemberRepository);
    }

    @Bean
    SchoolService schoolService(
            final SchoolRepository repository,
            final StaffMemberRepository staffMemberRepository,
            final PersonRepository personRepository,
            final ClassroomRepository classroomRepository,
            final SchoolMapper mapper,
            final SchoolPolicy policy
    ) {
        //@formatter:off
        return new SchoolService(repository, staffMemberRepository, personRepository, classroomRepository, mapper,
                                 policy);
        //@formatter:on
    }

}
