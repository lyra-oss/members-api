package edu.lyra.members.api.school.rest;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.teacher.domain.TeacherRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class SchoolRestConfiguration {

    @Bean
    SchoolPolicy schoolPolicy(
            final ClassroomRepository classroomRepository,
            final TeacherRepository teacherRepository
    ) {
        return new SchoolPolicy(classroomRepository, teacherRepository);
    }

    @Bean
    SchoolAdapter schoolAdapter(
            final SchoolRepository repository,
            final TeacherRepository teacherRepository,
            final ClassroomRepository classroomRepository,
            final SchoolMapper mapper,
            final SchoolPolicy policy
    ) {
        return new SchoolAdapter(repository, teacherRepository, classroomRepository, mapper, policy);
    }

}
