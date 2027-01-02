package edu.lyra.members.api.adult.application;

import java.util.UUID;

import edu.lyra.members.api.adult.Role;
import edu.lyra.members.api.adult.domain.Adult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParentPolicyTest
        extends RolePolicyFixture {

    private ParentPolicy policy;

    @BeforeEach
    void setUp() {
        this.policy = new ParentPolicy(this.roleRevocation);
    }

    @Override
    Role role() {
        return Role.PARENT;
    }

    @Override
    String authority() {
        return "parent";
    }

    @Override
    void authorizeUpdate(final Adult adult) {
        this.policy.authorizeUpdate(adult);
    }

    @Override
    void authorizeDelete(final Adult adult) {
        this.policy.authorizeDelete(adult);
    }

    @Test
    void onlyTheParentThemselfOrAnAdminReadsAParent() {
        final UUID id = UUID.randomUUID();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(id));
        authenticateAs(UUID.randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(id));
        authenticateAs(id, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeRead(id));
        authenticateAs(UUID.randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeRead(id));
    }

    @Test
    void onlyAnAdminListsParents() {
        authenticateAs(UUID.randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, this.policy::authorizeListing);
        authenticateAs(UUID.randomUUID(), "admin");
        assertDoesNotThrow(this.policy::authorizeListing);
    }

}
