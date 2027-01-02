package edu.lyra.members.api.adult.application;

import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.AfterEach;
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

/** Who may update or delete the holder of a role: the holder or an admin, and a deletion only if no guard vetoes it. */
@ExtendWith(MockitoExtension.class)
abstract class RolePolicyFixture {

    @Mock
    RoleRevocation roleRevocation;

    abstract Role role();

    // The name of the role in the token of its holder.
    abstract String authority();

    abstract void authorizeUpdate(Adult adult);

    abstract void authorizeDelete(Adult adult);

    static Adult anAdult(final UUID id) {
        return Adult.builder().id(id).build();
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void allowsAnAdminToUpdateAnyHolderOfTheRole() {
        authenticateAs(UUID.randomUUID(), "admin");
        assertDoesNotThrow(() -> authorizeUpdate(anAdult(UUID.randomUUID())));
    }

    @Test
    void allowsTheHolderToUpdateTheirOwnAccount() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, authority());
        assertDoesNotThrow(() -> authorizeUpdate(anAdult(id)));
    }

    @Test
    void rejectsAHolderActingOnAnotherOne() {
        authenticateAs(UUID.randomUUID(), authority());
        final Adult other = anAdult(UUID.randomUUID());
        assertThrows(AccessDeniedException.class, () -> authorizeUpdate(other));
        assertThrows(AccessDeniedException.class, () -> authorizeDelete(other));
        verifyNoInteractions(this.roleRevocation);
    }

    @Test
    void rejectsAnUnauthenticatedCaller() {
        final Adult adult = anAdult(UUID.randomUUID());
        assertThrows(AccessDeniedException.class, () -> authorizeUpdate(adult));
        assertThrows(AccessDeniedException.class, () -> authorizeDelete(adult));
    }

    @Test
    void asksTheGuardsBeforeAllowingADeletion() {
        final UUID id = UUID.randomUUID();
        authenticateAs(id, authority());
        authorizeDelete(anAdult(id));
        verify(this.roleRevocation).verify(id, role());
    }

    @Test
    void propagatesTheRefusalOfAGuard() {
        authenticateAs(UUID.randomUUID(), "admin");
        final UUID id = UUID.randomUUID();
        doThrow(new IllegalStateException("still referenced")).when(this.roleRevocation).verify(id, role());
        final Adult adult = anAdult(id);
        assertThrows(IllegalStateException.class, () -> authorizeDelete(adult));
    }

}
