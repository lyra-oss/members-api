package edu.lyra.members.api.school.rest;

import edu.lyra.members.api.person.PersonSummary;
import edu.lyra.members.api.school.application.SchoolView;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.PagedResourcesAssembler;

@Configuration
class SchoolRestConfiguration {

    @Bean
    SchoolAdapter schoolAdapter(
            final SchoolRestMapper mapper,
            final PagedResourcesAssembler<SchoolView> pagedAssembler
    ) {
        return new SchoolAdapter(mapper, pagedAssembler);
    }

    @Bean
    TeacherSummaryAdapter teacherSummaryAdapter(
            final SchoolRestMapper mapper,
            final PagedResourcesAssembler<PersonSummary> pagedAssembler
    ) {
        return new TeacherSummaryAdapter(mapper, pagedAssembler);
    }

}
