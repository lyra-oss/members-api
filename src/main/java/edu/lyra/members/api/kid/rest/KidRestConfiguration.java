package edu.lyra.members.api.kid.rest;

import edu.lyra.members.api.kid.application.KidView;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.PagedResourcesAssembler;

@Configuration
class KidRestConfiguration {

    @Bean
    KidAdapter kidAdapter(
            final KidRestMapper mapper,
            final PagedResourcesAssembler<KidView> pagedAssembler
    ) {
        return new KidAdapter(mapper, pagedAssembler);
    }

}
