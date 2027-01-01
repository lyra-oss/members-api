package edu.lyra.members.api.adult.application;

import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;

@ExtendWith(MockitoExtension.class)
abstract class AdultServiceFixture {

    final AdultMapper mapper = Mappers.getMapper(AdultMapper.class);

    @Mock
    AdultRepository adultRepository;
    @Mock
    AdultViewRepository views;
    @Mock
    RoleRevocation  roleRevocation;
    @Mock
    AdultPolicy     policy;

    AdultQueryService   queries;
    AdultCommandService commands;

    @BeforeEach
    void setUp() {
        authenticateAs(UUID.randomUUID());
        this.queries = new AdultQueryService(this.views, this.policy);
        this.commands = new AdultCommandService(this.adultRepository, this.roleRevocation, this.policy);
    }

    static Adult anAdult(final UUID id) {
        //@formatter:off
        return Adult.builder().id(id)
                     .name("Esteban")
                     .surname("Cristóbal")
                     .mail("esteban.cristobal@example.com")
                     .build();
        //@formatter:on
    }

    static Adult aTeacher() {
        final Adult adult = anAdult(UUID.randomUUID());
        adult.setTeacher(true);
        return adult;
    }

    @AfterEach
    void forgetTheCaller() {
        SecurityContextHolder.clearContext();
    }

}
