package edu.lyra.members.api.adult.rest;

import edu.lyra.members.api.adult.application.AdultView;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.PagedResourcesAssembler;

@Configuration
class AdultRestConfiguration {

    @Bean
    AdultAdapter adultAdapter(
            final AdultRestMapper mapper,
            final PagedResourcesAssembler<AdultView> pagedAssembler
    ) {
        return new AdultAdapter(mapper, pagedAssembler);
    }

    @Bean
    ParentAdapter parentAdapter(
            final AdultRestMapper mapper,
            final PagedResourcesAssembler<AdultView> pagedAssembler
    ) {
        return new ParentAdapter(mapper, pagedAssembler);
    }

    @Bean
    TeacherAdapter teacherAdapter(
            final AdultRestMapper mapper,
            final PagedResourcesAssembler<AdultView> pagedAssembler
    ) {
        return new TeacherAdapter(mapper, pagedAssembler);
    }

}
