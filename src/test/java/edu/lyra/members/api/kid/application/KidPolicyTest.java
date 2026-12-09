package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;

import static java.util.UUID.randomUUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class KidPolicyTest
        extends KidPolicyFixture {

    @Test
    void aRegisteredParentWithTheRoleRegistersKids() {
        final UUID subject = randomUUID();
        when(this.adultDirectory.lockIfParent(subject)).thenReturn(true);
        authenticateAs(subject, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeCreate(subject));
    }

    @Test
    void theParentRoleAloneDoesNotRegisterKids() {
        final UUID subject = randomUUID();
        when(this.adultDirectory.lockIfParent(subject)).thenReturn(false);
        authenticateAs(subject, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate(subject));
    }

    @Test
    void aParentAccountWithoutTheRoleDoesNotRegisterKids() {
        final UUID subject = randomUUID();
        authenticateAs(subject);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate(subject));
        verifyNoInteractions(this.adultDirectory);
    }

    @Test
    void anAdminOrTheirParentDeletesAKid() {
        final UUID parentId = randomUUID();
        final Kid  kid      = aKid(parentId, randomUUID());
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeDelete(kid));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeDelete(kid));
    }

    @Test
    void nobodyElseDeletesAKidNotEvenTheirTutorOrDirector() {
        final UUID teacherId = randomUUID();
        final Kid  tutored   = aKid(randomUUID(), this.aClassroomWithTutor(teacherId));
        final Kid  directed  = aKid(randomUUID(), this.aClassroomDirectedBy(teacherId));
        final Kid  orphan    = aKid(null, null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(tutored));
        authenticateAs(teacherId, "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(tutored));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(directed));
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(tutored));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(orphan));
    }

    @Test
    void aKidIsReadByAnAdminTheirParentATeacherOfTheirClassroomOrTheDirector() {
        final UUID parentId  = randomUUID();
        final UUID teacherId = randomUUID();
        final UUID taught    = randomUUID();
        final Kid  kid       = aKid(parentId, taught);
        when(this.classroomDirectory.isTaughtOrTutoredBy(taught, teacherId)).thenReturn(true);
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeRead(kid));
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeRead(kid));
        assertDoesNotThrow(() -> this.policy.authorizeRead(aKid(parentId, this.aClassroomDirectedBy(teacherId))));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeRead(kid));
    }

    @Test
    void aKidIsNotReadByAnyoneElse() {
        final Kid enrolled   = aKid(randomUUID(), randomUUID());
        final Kid unenrolled = aKid(randomUUID(), null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(enrolled));
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(enrolled));
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(enrolled));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(unenrolled));
    }

}
