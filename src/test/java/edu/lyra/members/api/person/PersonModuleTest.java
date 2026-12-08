package edu.lyra.members.api.person;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.person.application.PersonService;
import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ApplicationModuleTest(extraIncludes = { "config", "exceptions" })
@Import(TestJwtDecoderConfiguration.class)
class PersonModuleTest {

    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private PersonService    personService;

    @Test
    void runsOnItsOwnWithNoOtherModuleGuardingItsRoles() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id);
        this.personRepository.save(Person.builder().id(id).name("Marta").surname("Ibáñez")
                                         .mail("marta.ibanez@example.com").build());
        assertTrue(this.personService.grantTeacherRole(id));
        assertTrue(this.personRepository.findByIdAndTeacherTrue(id).isPresent());
        assertTrue(this.personService.revokeTeacherRole(id));
        assertFalse(this.personRepository.findByIdAndTeacherTrue(id).isPresent());
    }

    private static void authenticateAs(final UUID subject) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject(subject.toString()).build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_admin"))));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

}
