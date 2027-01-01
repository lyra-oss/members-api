package edu.lyra.members.api.adult;

import java.util.UUID;

import edu.lyra.members.api.adult.application.AdultCommandService;
import edu.lyra.members.api.adult.application.TeacherQueryService;
import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.config.security.Permission;
import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static edu.lyra.members.api.config.security.TestAuthentication.authenticateWithoutAPerson;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ApplicationModuleTest(extraIncludes = { "config", "exceptions" })
@Import(TestJwtDecoderConfiguration.class)
@Tag("spring")
class AdultModuleTest {

    @Autowired
    private AdultRepository adultRepository;
    @Autowired
    private AdultCommandService adultService;

    @Autowired
    private TeacherQueryService teacherService;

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

    // No module says where teachers work, so an application, which reads its own school's alone, reads none.
    @Test
    void showsAnApplicationNoTeacherWhileNoModuleSaysWhereTheyWork() {
        authenticateAs(UUID.randomUUID(), "admin");
        this.adultRepository.save(Adult.builder().id(UUID.randomUUID()).name("Luis").surname("Gil")
                                       .mail("luis.gil@example.com").teacher(true).build());
        authenticateWithoutAPerson(Permission.TEACHERS_READ);

        assertTrue(this.teacherService.findAll(PageRequest.of(0, 20)).isEmpty());
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

}
