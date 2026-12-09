package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;

import static java.util.UUID.randomUUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KidBindingPolicyTest
        extends KidPolicyFixture {

    @Test
    void anAdminBindsAnyKidToAnyParent() {
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.associations.authorizeBinding(aKidCreatedBy(randomUUID(), randomUUID()), randomUUID()));
    }

    @Test
    void aParentClaimsAKidTheyRegisteredWhileNobodyElseHasThem() {
        final UUID id = randomUUID();
        authenticateAs(id, "parent");
        assertDoesNotThrow(() -> this.associations.authorizeBinding(aKidCreatedBy(id, null), id));
        assertDoesNotThrow(() -> this.associations.authorizeBinding(aKidCreatedBy(id, id), id));
    }

    @Test
    void aParentCannotTakeBackAKidWhoNowHasAnotherParent() {
        final UUID id  = randomUUID();
        final Kid  kid = aKidCreatedBy(id, randomUUID());
        authenticateAs(id, "parent");
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeBinding(kid, id));
    }

    @Test
    void aParentCannotClaimAKidSomeoneElseRegistered() {
        final UUID id  = randomUUID();
        final Kid  kid = aKidCreatedBy(randomUUID(), null);
        authenticateAs(id, "parent");
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeBinding(kid, id));
    }

    @Test
    void aParentCannotBindAKidToSomeoneElse() {
        final UUID id    = randomUUID();
        final UUID other = randomUUID();
        final Kid  kid   = aKidCreatedBy(id, null);
        authenticateAs(id, "parent");
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeBinding(kid, other));
    }

    @Test
    void aTeacherCannotBindAKid() {
        final UUID id  = randomUUID();
        final Kid  kid = aKidCreatedBy(id, null);
        authenticateAs(id, "teacher");
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeBinding(kid, id));
    }

}
