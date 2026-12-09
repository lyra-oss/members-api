package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;

import static java.util.UUID.randomUUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KidMovePolicyTest
        extends KidPolicyFixture {

    @Test
    void theTargetsTutorOrDirectorTakesInAKidWithNoClassroom() {
        final UUID teacherId = randomUUID();
        final Kid  kid       = aKid(randomUUID(), null);
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, moveTo(this.aClassroomWithTutor(teacherId))));
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, moveTo(this.aClassroomDirectedBy(teacherId))));
    }

    @Test
    void aDirectorWhoMovesAKidCannotEditThemInTheSameRequest() {
        final UUID directorId = randomUUID();
        final UUID classroom  = this.aClassroomDirectedBy(directorId);
        final Kid  kid        = aKid(randomUUID(), null);
        final UpdateKidCommand renameAndMove = new UpdateKidCommand("New", null, null, null, classroom);
        authenticateAs(directorId, "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, renameAndMove));
    }

    @Test
    void aKidIsNotMovedByAnyoneWithoutRightsOverTheTarget() {
        final UUID parentId  = randomUUID();
        final UUID classroom = this.aClassroomWithTutor(randomUUID());
        final Kid  kid       = aKid(parentId, null);
        final UpdateKidCommand move = moveTo(classroom);
        authenticateAs(parentId, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, move));
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, move));
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeEnrolment(kid, classroom));
    }

    @Test
    void movingAKidTakesRightsOverTheClassroomTheyLeaveToo() {
        final UUID teacherId = randomUUID();
        final UUID target    = this.aClassroomWithTutor(teacherId);
        final Kid  elsewhere = aKid(randomUUID(), this.aClassroomWithTutor(randomUUID()));
        final UpdateKidCommand move = moveTo(target);
        authenticateAs(teacherId, "teacher");
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeEnrolment(elsewhere, target));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(elsewhere, move));
    }

    @Test
    void rightsOverBothClassroomsOrAnAdminMoveAKid() {
        final UUID teacherId = randomUUID();
        final UUID source    = this.aClassroomDirectedBy(teacherId);
        final UUID target    = this.aClassroomWithTutor(teacherId);
        final Kid  kid       = aKid(randomUUID(), source);
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.associations.authorizeEnrolment(kid, target));
        assertDoesNotThrow(() -> this.associations.authorizeEnrolment(kid, source));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.associations.authorizeEnrolment(kid, randomUUID()));
    }

}
