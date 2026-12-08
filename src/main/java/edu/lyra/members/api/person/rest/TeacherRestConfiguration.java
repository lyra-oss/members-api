package edu.lyra.members.api.person.rest;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.person.domain.PersonRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class TeacherRestConfiguration {

    @Bean
    TeacherPolicy teacherPolicy(
            final ClassroomRepository classroomRepository,
            final StaffMemberRepository staffMemberRepository
    ) {
        return new TeacherPolicy(classroomRepository, staffMemberRepository);
    }

    @Bean
    TeacherAdapter teacherAdapter(
            final PersonRepository personRepository,
            final SchoolRepository schoolRepository,
            final StaffMemberRepository staffMemberRepository,
            final ClassroomRepository classroomRepository,
            final TeacherMapper mapper,
            final TeacherPolicy policy
    ) {
        //@formatter:off
        return new TeacherAdapter(personRepository, schoolRepository, staffMemberRepository, classroomRepository,
                                  mapper, policy);
        //@formatter:on
    }

}
