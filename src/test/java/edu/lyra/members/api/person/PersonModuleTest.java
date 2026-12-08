package edu.lyra.members.api.person;

import java.util.UUID;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.person.application.PersonService;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ApplicationModuleTest(extraIncludes = { "config", "exceptions" })
@Import(TestJwtDecoderConfiguration.class)
@Tag("spring")
class PersonModuleTest {

    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private PersonService    personService;

    @Test
    void runsOnItsOwnWithNoOtherModuleGuardingItsRoles() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "admin");
        this.personRepository.save(Person.builder().id(id).name("Marta").surname("Ibáñez")
                                         .mail("marta.ibanez@example.com").build());
        assertTrue(this.personService.grantTeacherRole(id));
        assertTrue(this.personRepository.findByIdAndTeacherTrue(id).isPresent());
        assertTrue(this.personService.revokeTeacherRole(id));
        assertFalse(this.personRepository.findByIdAndTeacherTrue(id).isPresent());
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

}
