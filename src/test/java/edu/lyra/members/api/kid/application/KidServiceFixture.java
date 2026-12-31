package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.adult.AdultDirectory;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.school.ClassroomDirectory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
abstract class KidServiceFixture {

    final KidMapper mapper = Mappers.getMapper(KidMapper.class);

    @Mock
    KidRepository      kidRepository;
    @Mock
    AdultDirectory     adultDirectory;
    @Mock
    ClassroomDirectory classroomDirectory;

    KidPolicy policy;

    KidAssociationsPolicy associationsPolicy;

    KidQueryService   queries;
    KidCommandService commands;

    KidAssociationsQueryService   associationsQueries;
    KidAssociationsCommandService associationsCommands;

    @BeforeEach
    void setUp() {
        authenticateAs(UUID.randomUUID());
        this.policy = mock(KidPolicy.class);
        this.associationsPolicy = mock(KidAssociationsPolicy.class);
        this.queries = new KidQueryService(this.kidRepository, this.mapper, this.policy);
        this.commands = new KidCommandService(this.kidRepository, this.adultDirectory, this.classroomDirectory,
                                              this.mapper, this.policy);
        this.associationsQueries = new KidAssociationsQueryService(this.kidRepository, this.adultDirectory,
                                                                   this.classroomDirectory, this.mapper,
                                                                   this.associationsPolicy);
        this.associationsCommands = new KidAssociationsCommandService(this.kidRepository, this.adultDirectory,
                                                                      this.classroomDirectory, this.associationsPolicy);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    static Kid aKid() {
        final Kid kid = new Kid();
        kid.setName("Alicia");
        kid.setSurname("Cristóbal");
        kid.setBirthdate(LocalDate.of(2019, 12, 12));
        ReflectionTestUtils.setField(kid, "id", UUID.randomUUID());
        return kid;
    }

}
