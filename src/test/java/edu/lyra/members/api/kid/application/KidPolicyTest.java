package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
import static java.util.UUID.randomUUID;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

class KidPolicyTest
        extends KidPolicyFixture {

    @Test
    void aRegisteredParentRegistersKids() {
        final UUID subject = randomUUID();
        when(this.adultDirectory.lockIfParent(subject)).thenReturn(true);
        authenticateAs(subject);
        assertDoesNotThrow(() -> this.policy.authorizeCreate(subject));
    }

    @Test
    void anAdultWhoIsNotAParentDoesNotRegisterKids() {
        final UUID subject = randomUUID();
        when(this.adultDirectory.lockIfParent(subject)).thenReturn(false);
        authenticateAs(subject);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate(subject));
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
        final UUID teacherId  = randomUUID();
        final Kid  tutored    = aKid(randomUUID(), this.aClassroomWithTutor(teacherId));
        final Kid  directed   = aKid(randomUUID(), this.aClassroomDirectedBy(teacherId));
        final Kid  unenrolled = aKid(randomUUID(), null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(tutored));
        authenticateAs(teacherId, "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(tutored));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(directed));
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(tutored));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(unenrolled));
    }

    @Test
    void aKidIsReadByAnAdminTheirParentATeacherOfTheirClassroomOrTheDirector() {
        final UUID parentId  = randomUUID();
        final UUID teacherId = randomUUID();
        final UUID taught    = randomUUID();
        final Kid  kid       = aKid(parentId, taught);
        when(this.classroomDirectory.isTaughtOrTutoredBy(taught, teacherId)).thenReturn(true);
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeRead(view(kid)));
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeRead(view(kid)));
        assertDoesNotThrow(() -> this.policy.authorizeRead(view(aKid(parentId, this.aClassroomDirectedBy(teacherId)))));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeRead(view(kid)));
    }

    @Test
    void aKidIsNotReadByAnyoneElse() {
        final Kid enrolled   = aKid(randomUUID(), randomUUID());
        final Kid unenrolled = aKid(randomUUID(), null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(view(enrolled)));
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(view(enrolled)));
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(view(enrolled)));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(view(unenrolled)));
    }

    private static KidView view(final Kid kid) {
        return Mappers.getMapper(KidMapper.class).toView(kid);
    }

}
