package edu.lyra.members.api.school;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.person.RoleRevocationGuard;
import edu.lyra.members.api.school.application.SchoolCommand;
import edu.lyra.members.api.school.application.SchoolService;
import edu.lyra.members.api.school.exceptions.TeacherAssignedToSchoolException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(extraIncludes = { "config", "exceptions" })
@Import(TestJwtDecoderConfiguration.class)
class SchoolModuleTest {

    @MockitoBean
    private PersonDirectory     personDirectory;
    @Autowired
    private SchoolService       schoolService;
    @Autowired
    private RoleRevocationGuard teacherRoleGuard;

    @Test
    void runsWithOnlyThePersonModulesApiAndGuardsItsTeachers() {
        final UUID teacherId = UUID.randomUUID();
        authenticateAs(UUID.randomUUID());
        when(this.personDirectory.lockIfTeacher(teacherId)).thenReturn(true);
        final UUID schoolId = this.schoolService.create(new SchoolCommand("Gloria Fuertes")).id();
        assertTrue(this.schoolService.assignTeacher(schoolId, teacherId));
        assertThrows(TeacherAssignedToSchoolException.class,
                     () -> this.teacherRoleGuard.verifyRevocable(teacherId));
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
