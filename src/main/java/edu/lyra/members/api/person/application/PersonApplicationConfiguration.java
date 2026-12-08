package edu.lyra.members.api.person.application;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PersonApplicationConfiguration {

    @Bean
    PersonService personService(
            final PersonRepository personRepository,
            final StaffMemberRepository staffMemberRepository,
            final ClassroomRepository classroomRepository,
            final KidRepository kidRepository,
            final PersonMapper mapper
    ) {
        return new PersonService(personRepository, staffMemberRepository, classroomRepository, kidRepository, mapper);
    }

    @Bean
    ParentPolicy parentPolicy(final KidRepository kidRepository) {
        return new ParentPolicy(kidRepository);
    }

    @Bean
    ParentService parentService(
            final PersonRepository personRepository,
            final KidRepository kidRepository,
            final PersonMapper mapper,
            final ParentPolicy policy
    ) {
        return new ParentService(personRepository, kidRepository, mapper, policy);
    }

    @Bean
    TeacherPolicy teacherPolicy(
            final ClassroomRepository classroomRepository,
            final StaffMemberRepository staffMemberRepository
    ) {
        return new TeacherPolicy(classroomRepository, staffMemberRepository);
    }

    @Bean
    TeacherService teacherService(
            final PersonRepository personRepository,
            final SchoolRepository schoolRepository,
            final StaffMemberRepository staffMemberRepository,
            final ClassroomRepository classroomRepository,
            final PersonMapper mapper,
            final TeacherPolicy policy
    ) {
        //@formatter:off
        return new TeacherService(personRepository, schoolRepository, staffMemberRepository, classroomRepository,
                                  mapper, policy);
        //@formatter:on
    }

}
