package edu.lyra.members.api.kid.application;

import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.school.ClassroomDirectory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;

import static java.util.UUID.randomUUID;

import static org.instancio.Instancio.of;
import static org.instancio.Select.field;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KidPolicyTest {

    @Mock
    private PersonDirectory personDirectory;

    @Mock
    private ClassroomDirectory classroomDirectory;

    private KidPolicy policy;

    @BeforeEach
    void setUp() {
        this.policy = new KidPolicy(this.personDirectory, this.classroomDirectory);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void aRegisteredParentWithTheRoleRegistersKids() {
        final UUID subject = randomUUID();
        when(this.personDirectory.lockIfParent(subject)).thenReturn(true);
        authenticateAs(subject, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeCreate(subject));
    }

    @Test
    void theParentRoleAloneDoesNotRegisterKids() {
        final UUID subject = randomUUID();
        when(this.personDirectory.lockIfParent(subject)).thenReturn(false);
        authenticateAs(subject, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate(subject));
    }

    @Test
    void aParentAccountWithoutTheRoleDoesNotRegisterKids() {
        final UUID subject = randomUUID();
        authenticateAs(subject);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate(subject));
        verifyNoInteractions(this.personDirectory);
    }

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

    private UUID aClassroomWithTutor(final UUID tutorId) {
        final UUID classroomId = randomUUID();
        lenient().when(this.classroomDirectory.tutorOf(classroomId)).thenReturn(Optional.ofNullable(tutorId));
        return classroomId;
    }

    private static Kid aKid(final UUID parentId, final UUID classroomId) {
        //@formatter:off
        return of(Kid.class).set(field(Kid.class, "parentId"), parentId)
                            .set(field(Kid.class, "classroomId"), classroomId)
                            .create();
        //@formatter:on
    }

    private static UpdateKidCommand newName() {
        return new UpdateKidCommand("New", null, null, null, null);
    }

    @Test
    void theTutorEditsTheKidsOfTheirClassroom() {
        final UUID tutorId = randomUUID();
        final Kid  kid     = aKid(null, this.aClassroomWithTutor(tutorId));
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, newName()));
    }

    @Test
    void nobodyElseEditsAKid() {
        final Kid enrolled   = aKid(randomUUID(), this.aClassroomWithTutor(randomUUID()));
        final Kid unenrolled = aKid(randomUUID(), null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(enrolled, newName()));
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(enrolled, newName()));
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(enrolled, newName()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(unenrolled, newName()));
    }

    @Test
    void anUpdateThatChangesNothingStillNeedsTheRightToEdit() {
        final Kid kid = aKid(randomUUID(), null);
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class,
                     () -> this.policy.authorizeUpdate(kid, new UpdateKidCommand(null, null, null, null, null)));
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
        authenticateAs(parentId, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid,
                                                                                    new UpdateKidCommand(null, null,
                                                                                                         null,
                                                                                                         randomUUID(),
                                                                                                         null)));
    }

    @Test
    void theTargetsTutorOrDirectorTakesInAKidWithNoClassroom() {
        final UUID teacherId = randomUUID();
        final Kid  kid       = aKid(randomUUID(), null);
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, moveTo(this.aClassroomWithTutor(teacherId))));
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, moveTo(this.aClassroomDirectedBy(teacherId))));
    }

    private static UpdateKidCommand moveTo(final UUID classroomId) {
        return new UpdateKidCommand(null, null, null, null, classroomId);
    }

    private UUID aClassroomDirectedBy(final UUID directorId) {
        final UUID classroomId = this.aClassroomWithTutor(randomUUID());
        lenient().when(this.classroomDirectory.isDirectedBy(classroomId, directorId)).thenReturn(true);
        return classroomId;
    }

    @Test
    void aDirectorWhoMovesAKidCannotEditThemInTheSameRequest() {
        final UUID directorId = randomUUID();
        final UUID classroom  = this.aClassroomDirectedBy(directorId);
        final Kid  kid        = aKid(randomUUID(), null);
        authenticateAs(directorId, "teacher");
        assertThrows(AccessDeniedException.class,
                     () -> this.policy.authorizeUpdate(kid, new UpdateKidCommand("New", null, null, null, classroom)));
    }

    @Test
    void aKidIsNotMovedByAnyoneWithoutRightsOverTheTarget() {
        final UUID parentId  = randomUUID();
        final UUID classroom = this.aClassroomWithTutor(randomUUID());
        final Kid  kid       = aKid(parentId, null);
        authenticateAs(parentId, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, moveTo(classroom)));
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, moveTo(classroom)));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeEnrolment(kid, classroom));
    }

    @Test
    void movingAKidTakesRightsOverTheClassroomTheyLeaveToo() {
        final UUID teacherId = randomUUID();
        final UUID target    = this.aClassroomWithTutor(teacherId);
        final Kid  elsewhere = aKid(randomUUID(), this.aClassroomWithTutor(randomUUID()));
        authenticateAs(teacherId, "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeEnrolment(elsewhere, target));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(elsewhere, moveTo(target)));
    }

    @Test
    void rightsOverBothClassroomsOrAnAdminMoveAKid() {
        final UUID teacherId = randomUUID();
        final UUID source    = this.aClassroomDirectedBy(teacherId);
        final UUID target    = this.aClassroomWithTutor(teacherId);
        final Kid  kid       = aKid(randomUUID(), source);
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeEnrolment(kid, target));
        assertDoesNotThrow(() -> this.policy.authorizeEnrolment(kid, source));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeEnrolment(kid, randomUUID()));
    }

    @Test
    void anAdminTheTutorOrTheDirectorTakesAKidOut() {
        final UUID teacherId = randomUUID();
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUnenrolment(this.aClassroomWithTutor(teacherId)));
        assertDoesNotThrow(() -> this.policy.authorizeUnenrolment(this.aClassroomDirectedBy(teacherId)));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeUnenrolment(randomUUID()));
    }

    @Test
    void nobodyElseTakesAKidOut() {
        final UUID classroom = this.aClassroomWithTutor(randomUUID());
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUnenrolment(classroom));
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
    void anAdminBindsAnyKidToAnyParent() {
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeBinding(aKidCreatedBy(randomUUID(), randomUUID()), randomUUID()));
    }

    private static Kid aKidCreatedBy(final UUID creatorId, final UUID parentId) {
        final Kid kid = new Kid();
        ReflectionTestUtils.setField(kid, "id", randomUUID());
        ReflectionTestUtils.setField(kid, "createdBy", creatorId.toString());
        kid.setParentId(parentId);
        return kid;
    }

    @Test
    void aParentClaimsAKidTheyRegisteredWhileNobodyElseHasThem() {
        final UUID id = randomUUID();
        authenticateAs(id, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeBinding(aKidCreatedBy(id, null), id));
        assertDoesNotThrow(() -> this.policy.authorizeBinding(aKidCreatedBy(id, id), id));
    }

    @Test
    void aParentCannotTakeBackAKidWhoNowHasAnotherParent() {
        final UUID id  = randomUUID();
        final Kid  kid = aKidCreatedBy(id, randomUUID());
        authenticateAs(id, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeBinding(kid, id));
    }

    @Test
    void aParentCannotClaimAKidSomeoneElseRegistered() {
        final UUID id  = randomUUID();
        final Kid  kid = aKidCreatedBy(randomUUID(), null);
        authenticateAs(id, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeBinding(kid, id));
    }

    @Test
    void aParentCannotBindAKidToSomeoneElse() {
        final UUID id    = randomUUID();
        final UUID other = randomUUID();
        final Kid  kid   = aKidCreatedBy(id, null);
        authenticateAs(id, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeBinding(kid, other));
    }

    @Test
    void aTeacherCannotBindAKid() {
        final UUID id  = randomUUID();
        final Kid  kid = aKidCreatedBy(id, null);
        authenticateAs(id, "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeBinding(kid, id));
    }

    @Test
    void anAdminATeacherOfTheClassroomOrTheDirectorListsItsKids() {
        final UUID teacherId = randomUUID();
        final UUID taught    = randomUUID();
        when(this.classroomDirectory.isTaughtOrTutoredBy(taught, teacherId)).thenReturn(true);
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeClassroomListing(taught));
        assertDoesNotThrow(() -> this.policy.authorizeClassroomListing(this.aClassroomDirectedBy(teacherId)));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeClassroomListing(taught));
    }

    @Test
    void nobodyElseListsAClassroomsKids() {
        final UUID classroom = randomUUID();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeClassroomListing(classroom));
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeClassroomListing(classroom));
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeClassroomListing(classroom));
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

    @Test
    void aPlaceOnTheStaffCountsForNothingWithoutTheTeacherRole() {
        final UUID staffId   = randomUUID();
        final UUID classroom = this.aClassroomDirectedBy(staffId);
        lenient().when(this.classroomDirectory.isTaughtOrTutoredBy(classroom, staffId)).thenReturn(true);
        authenticateAs(staffId, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeClassroomListing(classroom));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUnenrolment(classroom));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRead(aKid(randomUUID(), classroom)));
    }

    @Test
    void onlyThatParentOrAnAdminListsAParentsKids() {
        final UUID parentId = randomUUID();
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeParentListing(parentId));
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeParentListing(parentId));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeParentListing(parentId));
    }

}
