package edu.lyra.members.api.kid;

import java.time.LocalDate;
import java.util.UUID;

import edu.lyra.members.api.config.security.TestJwtDecoderConfiguration;
import edu.lyra.members.api.kid.application.CreateKidCommand;
import edu.lyra.members.api.kid.application.KidService;
import edu.lyra.members.api.kid.exceptions.ParentHasKidsException;
import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.person.RoleRevocationGuard;
import edu.lyra.members.api.school.ClassroomDirectory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ApplicationModuleTest(extraIncludes = { "config", "exceptions" })
@Import(TestJwtDecoderConfiguration.class)
@Tag("spring")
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
        authenticateAs(parentId, "parent");
        when(this.personDirectory.lockIfParent(parentId)).thenReturn(true);
        this.kidService.create(new CreateKidCommand("Alicia", "Cristóbal", LocalDate.of(2019, 12, 12)));
        assertThrows(ParentHasKidsException.class, () -> this.parentRoleGuard.verifyRevocable(parentId));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

}
