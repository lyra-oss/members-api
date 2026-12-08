package edu.lyra.members.api.classroom.rest;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ClassroomRestConfiguration {

    @Bean
    ClassroomPolicy classroomPolicy(final KidRepository kidRepository) {
        return new ClassroomPolicy(kidRepository);
    }

    @Bean
    ClassroomAdapter classroomAdapter(
            final ClassroomRepository classroomRepository,
            final SchoolRepository schoolRepository,
            final PersonRepository personRepository,
            final StaffMemberRepository staffMemberRepository,
            final KidRepository kidRepository,
            final ClassroomMapper mapper,
            final ClassroomPolicy policy
    ) {
        //@formatter:off
        return new ClassroomAdapter(classroomRepository, schoolRepository, personRepository, staffMemberRepository,
                                    kidRepository, mapper, policy);
        //@formatter:on
    }

}
