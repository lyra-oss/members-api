package edu.lyra.members.api.kid;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.kid.application.CreateKidCommand;
import edu.lyra.members.api.kid.application.KidService;
import edu.lyra.members.api.kid.exceptions.ParentHasKidsException;
import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.person.RoleRevocationGuard;
import edu.lyra.members.api.school.ClassroomDirectory;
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
import static org.mockito.Mockito.when;

@ApplicationModuleTest(extraIncludes = { "config", "exceptions" })
@Import(TestJwtDecoderConfiguration.class)
class KidModuleTest {

    @MockitoBean
    private PersonDirectory     personDirectory;
    @MockitoBean
    private ClassroomDirectory  classroomDirectory;
    @Autowired
    private KidService          kidService;
    @Autowired
    private RoleRevocationGuard parentRoleGuard;

    @Test
    void runsWithOnlyTheOtherModulesApisAndGuardsItsParents() {
        final UUID parentId = UUID.randomUUID();
        authenticateAs(parentId);
        when(this.personDirectory.lockIfParent(parentId)).thenReturn(true);
        this.kidService.create(new CreateKidCommand("Alicia", "Cristóbal", LocalDate.of(2019, 12, 12)));
        assertThrows(ParentHasKidsException.class, () -> this.parentRoleGuard.verifyRevocable(parentId));
    }

    private static void authenticateAs(final UUID subject) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject(subject.toString()).build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_parent"))));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

}
