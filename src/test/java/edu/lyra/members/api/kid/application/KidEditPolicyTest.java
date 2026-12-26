package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;

import static java.util.UUID.randomUUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KidEditPolicyTest
        extends KidPolicyFixture {

    @Test
    void anAdminChangesAnythingAboutAKid() {
        final Kid              kid     = aKid(randomUUID(), randomUUID());
        final UpdateKidCommand command = new UpdateKidCommand("New", "Name", null, randomUUID(), randomUUID());
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, command));
    }

    @Test
    void aParentEditsTheirOwnKid() {
        final UUID parentId = randomUUID();
        final Kid  kid      = aKid(parentId, this.aClassroomWithTutor(randomUUID()));
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, newName()));
    }

    @Test
    void theTutorEditsTheKidsOfTheirClassroom() {
        final UUID tutorId = randomUUID();
        final Kid  kid     = aKid(randomUUID(), this.aClassroomWithTutor(tutorId));
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, newName()));
    }

    @Test
    void nobodyElseEditsAKid() {
        final Kid enrolled   = aKid(randomUUID(), this.aClassroomWithTutor(randomUUID()));
        final Kid unenrolled = aKid(randomUUID(), null);
        final UpdateKidCommand rename = newName();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(enrolled, rename));
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(enrolled, rename));
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(enrolled, rename));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(unenrolled, rename));
    }

    @Test
    void anUpdateThatChangesNothingStillNeedsTheRightToEdit() {
        final Kid kid = aKid(randomUUID(), null);
        final UpdateKidCommand nothing = new UpdateKidCommand(null, null, null, null, null);
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, nothing));
    }

    @Test
    void repeatingTheKidsCurrentLinksIsNotAChange() {
        final UUID parentId  = randomUUID();
        final UUID classroom = this.aClassroomWithTutor(randomUUID());
        final Kid  kid       = aKid(parentId, classroom);
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(
                kid, new UpdateKidCommand("New", null, null, parentId, classroom)));
    }

    @Test
    void aParentCannotHandTheirKidToAnotherParent() {
        final UUID parentId = randomUUID();
        final Kid  kid      = aKid(parentId, null);
        final UpdateKidCommand handOver = new UpdateKidCommand(null, null, null, randomUUID(), null);
        authenticateAs(parentId, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, handOver));
    }

}
