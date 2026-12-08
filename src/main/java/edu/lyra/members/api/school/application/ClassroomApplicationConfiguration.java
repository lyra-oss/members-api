package edu.lyra.members.api.school.application;

import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.school.ClassroomDeletionGuard;
import edu.lyra.members.api.school.ClassroomDirectory;
import edu.lyra.members.api.school.domain.ClassroomRepository;
import edu.lyra.members.api.school.domain.SchoolRepository;
import edu.lyra.members.api.school.domain.StaffMemberRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ClassroomApplicationConfiguration {

    @Bean
    ClassroomDirectory classroomDirectory(final ClassroomRepository classroomRepository) {
        return new RepositoryClassroomDirectory(classroomRepository);
    }

    @Bean
    ClassroomPolicy classroomPolicy(final ObjectProvider<ClassroomDeletionGuard> deletionGuards) {
        return new ClassroomPolicy(deletionGuards.orderedStream().toList());
    }

    @Bean
    ClassroomService classroomService(
            final ClassroomRepository classroomRepository,
            final SchoolRepository schoolRepository,
            final PersonDirectory personDirectory,
            final StaffMemberRepository staffMemberRepository,
            final ClassroomMapper mapper,
            final ClassroomPolicy policy
    ) {
        //@formatter:off
        return new ClassroomService(classroomRepository, schoolRepository, personDirectory, staffMemberRepository,
                                    mapper, policy);
        //@formatter:on
    }

}
