package edu.lyra.members.api.kid.application;

import java.util.UUID;

import edu.lyra.members.api.kid.domain.Kid;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;

import static java.util.UUID.randomUUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

class KidAssociationsPolicyTest
        extends KidPolicyFixture {

    @Test
    void anAdminTheTutorOrTheDirectorTakesAKidOut() {
        final UUID teacherId = randomUUID();
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.associations.authorizeUnenrolment(this.aClassroomWithTutor(teacherId)));
        assertDoesNotThrow(() -> this.associations.authorizeUnenrolment(this.aClassroomDirectedBy(teacherId)));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.associations.authorizeUnenrolment(randomUUID()));
    }

    @Test
    void nobodyElseTakesAKidOut() {
        final UUID classroom = this.aClassroomWithTutor(randomUUID());
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeUnenrolment(classroom));
    }

    @Test
    void anAdminATeacherOfTheClassroomOrTheDirectorListsItsKids() {
        final UUID teacherId = randomUUID();
        final UUID taught    = randomUUID();
        when(this.classroomDirectory.isTaughtOrTutoredBy(taught, teacherId)).thenReturn(true);
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.associations.authorizeClassroomListing(taught));
        assertDoesNotThrow(() -> this.associations.authorizeClassroomListing(this.aClassroomDirectedBy(teacherId)));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.associations.authorizeClassroomListing(taught));
    }

    @Test
    void nobodyElseListsAClassroomsKids() {
        final UUID classroom = randomUUID();
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeClassroomListing(classroom));
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeClassroomListing(classroom));
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeClassroomListing(classroom));
    }

    @Test
    void aPlaceOnTheStaffCountsForNothingWithoutTheTeacherRole() {
        final UUID staffId   = randomUUID();
        final UUID classroom = this.aClassroomDirectedBy(staffId);
        lenient().when(this.classroomDirectory.isTaughtOrTutoredBy(classroom, staffId)).thenReturn(true);
        final Kid kid = aKid(randomUUID(), classroom);
        authenticateAs(staffId, "parent");
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeClassroomListing(classroom));
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeUnenrolment(classroom));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(kid));
    }

    @Test
    void onlyThatParentOrAnAdminListsAParentsKids() {
        final UUID parentId = randomUUID();
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.associations.authorizeParentListing(parentId));
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.associations.authorizeParentListing(parentId));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.associations.authorizeParentListing(parentId));
    }

}
