package edu.lyra.members.api.person.rest;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.parent.domain.ParentRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.teacher.domain.TeacherRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PersonRestConfiguration {

    @Bean
    PersonAdapter personAdapter(
            final PersonRepository personRepository,
            final ParentRepository parentRepository,
            final TeacherRepository teacherRepository,
            final SchoolRepository schoolRepository,
            final ClassroomRepository classroomRepository,
            final KidRepository kidRepository,
            final PersonMapper mapper
    ) {
        return new PersonAdapter(personRepository, parentRepository, teacherRepository, schoolRepository,
                                 classroomRepository, kidRepository, mapper);
    }

}
