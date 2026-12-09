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
class ParentPolicyTest {

    @Mock
    private RoleRevocation roleRevocation;

    private ParentPolicy policy;

    @BeforeEach
    void setUp() {
        this.policy = new ParentPolicy(this.roleRevocation);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void allowsAnAdminToUpdateAnyParent() {
        authenticateAs(UUID.randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(anAdult(UUID.randomUUID())));
    }

    private static Adult anAdult(final UUID id) {
        return Adult.builder().id(id).build();
    }

    @Test
    void allowsAParentToUpdateTheirOwnAccount() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(anAdult(id)));
    }

    @Test
    void rejectsAParentActingOnAnotherParent() {
        authenticateAs(UUID.randomUUID(), "parent");
        final Adult parent = anAdult(UUID.randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(parent));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(parent));
        verifyNoInteractions(this.roleRevocation);
    }

    @Test
    void rejectsSomeoneWithTheSameIdButAnotherRole() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "teacher");
        final Adult parent = anAdult(id);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(parent));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(parent));
    }

    @Test
    void rejectsAnUnauthenticatedCaller() {
        final Adult parent = anAdult(UUID.randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(parent));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(parent));
    }

    @Test
    void asksTheGuardsBeforeAllowingADeletion() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, "parent");
        this.policy.authorizeDelete(anAdult(id));
        verify(this.roleRevocation).verify(id, Role.PARENT);
    }

    @Test
    void propagatesTheRefusalOfAGuard() {
        authenticateAs(UUID.randomUUID(), "admin");
        final UUID id = UUID.randomUUID();
        doThrow(new IllegalStateException("still referenced")).when(this.roleRevocation).verify(id, Role.PARENT);
        final Adult parent = anAdult(id);
        assertThrows(IllegalStateException.class, () -> this.policy.authorizeDelete(parent));
    }

    @Test
    void onlyTheParentThemselfOrAnAdminReadsAParent() {
        final UUID   id     = UUID.randomUUID();
        final Adult parent = anAdult(id);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(parent));
        authenticateAs(UUID.randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(parent));
        authenticateAs(id, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeRead(parent));
        authenticateAs(UUID.randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeRead(parent));
    }

    @Test
    void onlyAnAdminListsParents() {
        authenticateAs(UUID.randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, this.policy::authorizeListing);
        authenticateAs(UUID.randomUUID(), "admin");
        assertDoesNotThrow(this.policy::authorizeListing);
    }

}
