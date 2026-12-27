package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Who may register for a role: anyone but whoever lost that same role to an admin. */
class RegistrationPolicyTest {

    private final RoleRevocation roleRevocation = new RoleRevocation(List.of());
    private final ParentPolicy   parentPolicy   = new ParentPolicy(this.roleRevocation);
    private final TeacherPolicy  teacherPolicy  = new TeacherPolicy(this.roleRevocation);
    private final Adult          adult          = Adult.builder().id(UUID.randomUUID()).build();

    @Test
    void whoeverLostNoRoleToAnAdminRegisters() {
        assertDoesNotThrow(() -> this.parentPolicy.authorizeRegistration(this.adult));
        assertDoesNotThrow(() -> this.teacherPolicy.authorizeRegistration(this.adult));
    }

    @Test
    void aParentRevokedByAnAdminRegistersAsATeacherOnly() {
        this.adult.setParentRevoked(true);
        assertThrows(AccessDeniedException.class, () -> this.parentPolicy.authorizeRegistration(this.adult));
        assertDoesNotThrow(() -> this.teacherPolicy.authorizeRegistration(this.adult));
    }

    @Test
    void aTeacherRevokedByAnAdminRegistersAsAParentOnly() {
        this.adult.setTeacherRevoked(true);
        assertThrows(AccessDeniedException.class, () -> this.teacherPolicy.authorizeRegistration(this.adult));
        assertDoesNotThrow(() -> this.parentPolicy.authorizeRegistration(this.adult));
    }

}
