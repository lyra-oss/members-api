package edu.lyra.members.api.classroom.rest;

import edu.lyra.members.api.classroom.domain.ClassroomRepository;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.teacher.domain.TeacherRepository;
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
            final TeacherRepository teacherRepository,
            final KidRepository kidRepository,
            final ClassroomMapper mapper,
            final ClassroomPolicy policy
    ) {
        return new ClassroomAdapter(classroomRepository, schoolRepository, teacherRepository, kidRepository, mapper,
                                    policy);
    }

}
