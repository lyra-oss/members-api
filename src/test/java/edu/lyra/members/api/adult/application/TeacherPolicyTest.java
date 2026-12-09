package edu.lyra.members.api.adult.application;

import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class TeacherPolicyTest {

    @Mock
    private RoleRevocation roleRevocation;

    private TeacherPolicy policy;

    @BeforeEach
    void setUp() {
        this.policy = new TeacherPolicy(this.roleRevocation);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void allowsAnAdminToUpdateAnyTeacher() {
        authenticateAs(UUID.randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(anAdult(UUID.randomUUID())));
    }

    private static Adult anAdult(final UUID id) {
        return Adult.builder().id(id).build();
    }

    @Test
    void allowsATeacherToUpdateTheirOwnAccount() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(anAdult(id)));
    }

    @Test
    void rejectsATeacherActingOnAnotherTeacher() {
        authenticateAs(UUID.randomUUID(), "teacher");
        final Adult teacher = anAdult(UUID.randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(teacher));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(teacher));
        verifyNoInteractions(this.roleRevocation);
    }

    @Test
    void rejectsSomeoneWithTheSameIdButAnotherRole() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "parent");
        final Adult teacher = anAdult(id);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(teacher));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(teacher));
    }

    @Test
    void rejectsAnUnauthenticatedCaller() {
        final Adult teacher = anAdult(UUID.randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(teacher));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(teacher));
    }

    @Test
    void asksTheGuardsBeforeAllowingADeletion() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "teacher");
        this.policy.authorizeDelete(anAdult(id));
        verify(this.roleRevocation).verify(id, Role.TEACHER);
    }

    @Test
    void propagatesTheRefusalOfAGuard() {
        authenticateAs(UUID.randomUUID(), "admin");
        final UUID id = UUID.randomUUID();
        doThrow(new IllegalStateException("still referenced")).when(this.roleRevocation).verify(id, Role.TEACHER);
        final Adult teacher = anAdult(id);
        assertThrows(IllegalStateException.class, () -> this.policy.authorizeDelete(teacher));
    }

}
