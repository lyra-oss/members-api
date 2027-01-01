package edu.lyra.members.api.adult.application;

import java.util.UUID;

import edu.lyra.members.api.adult.TeacherScope;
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
abstract class TeacherServiceFixture {

    final AdultMapper mapper = Mappers.getMapper(AdultMapper.class);

    @Mock
    AdultRepository adultRepository;
    @Mock
    AdultViewRepository views;

    @Mock
    TeacherScope scope;

    TeacherPolicy policy;

    TeacherQueryService   queries;
    TeacherCommandService commands;

    @BeforeEach
    void setUp() {
        authenticateAs(UUID.randomUUID());
        this.policy = mock(TeacherPolicy.class);
        this.queries = new TeacherQueryService(this.views, this.scope, new TeacherMailVisibility(this.views));
        this.commands = new TeacherCommandService(this.adultRepository, this.mapper, this.policy);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    static Adult aTeacher() {
        return Adult.builder().id(UUID.randomUUID()).name("Marta").surname("Ibáñez").mail("marta.ibanez@example.com")
                     .teacher(true).build();
    }

}
