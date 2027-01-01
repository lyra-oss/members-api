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
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
abstract class ParentServiceFixture {

    final AdultMapper mapper = Mappers.getMapper(AdultMapper.class);

    @Mock
    AdultRepository adultRepository;
    @Mock
    AdultViewRepository views;

    ParentPolicy policy;

    ParentQueryService   queries;
    ParentCommandService commands;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @BeforeEach
    void setUp() {
        authenticateAs(UUID.randomUUID());
        this.policy  = mock(ParentPolicy.class);
        this.queries = new ParentQueryService(this.views, this.policy);
        this.commands = new ParentCommandService(this.adultRepository, this.mapper, this.policy);
    }

    static Adult aParent() {
        return Adult.builder().id(UUID.randomUUID()).name("Esteban").surname("Cristóbal")
                     .mail("esteban.cristobal@example.com").parent(true).build();
    }

}
