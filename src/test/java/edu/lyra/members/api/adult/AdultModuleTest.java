package edu.lyra.members.api.adult;

import java.util.UUID;

import edu.lyra.members.api.adult.application.AdultService;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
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
class AdultModuleTest {

    @Autowired
    private AdultRepository adultRepository;
    @Autowired
    private AdultService    adultService;

    @Test
    void runsOnItsOwnWithNoOtherModuleGuardingItsRoles() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "admin");
        this.adultRepository.save(Adult.builder().id(id).name("Marta").surname("Ibáñez")
                                         .mail("marta.ibanez@example.com").build());
        assertTrue(this.adultService.grantTeacherRole(id));
        assertTrue(this.adultRepository.findByIdAndTeacherTrue(id).isPresent());
        assertTrue(this.adultService.revokeTeacherRole(id));
        assertFalse(this.adultRepository.findByIdAndTeacherTrue(id).isPresent());
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

}
