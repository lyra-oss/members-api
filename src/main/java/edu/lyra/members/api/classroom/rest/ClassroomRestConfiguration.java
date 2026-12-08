package edu.lyra.members.api.classroom.rest;

import edu.lyra.members.api.classroom.application.ClassroomView;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.PagedResourcesAssembler;

@Configuration
class ClassroomRestConfiguration {

    @Bean
    ClassroomAdapter classroomAdapter(
            final ClassroomRestMapper mapper,
            final PagedResourcesAssembler<ClassroomView> pagedAssembler
    ) {
        return new ClassroomAdapter(mapper, pagedAssembler);
    }

}
