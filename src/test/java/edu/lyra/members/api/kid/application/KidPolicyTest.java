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
    void authorizeCreateAllowsASubjectThatIsAParent() {
        final UUID subject = randomUUID();
        when(this.personDirectory.lockIfParent(subject)).thenReturn(true);
        assertDoesNotThrow(() -> this.policy.authorizeCreate(subject));
    }

    private static UUID aParentWithId(final UUID id) {
        return id;
    }

    @Test
    void authorizeCreateRejectsASubjectThatIsNotARegisteredParent() {
        final UUID subject = randomUUID();
        when(this.personDirectory.lockIfParent(subject)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate(subject));
    }

    @Test
    void allowsParentToUpdateOwnKidsFields() {
        final UUID   parentId = randomUUID();
        final UUID parent   = aParentWithId(parentId);
        final UUID classroom = aClassroomWithTutor(randomUUID());
        final Kid       kid       = aKid(parent, classroom);
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, parent, classroom));
    }

    private UUID aClassroomWithTutor(final UUID tutorId) {
        final UUID classroomId = randomUUID();
        lenient().when(this.classroomDirectory.tutorOf(classroomId)).thenReturn(Optional.ofNullable(tutorId));
        return classroomId;
    }

    private static Kid aKid(final UUID parent, final UUID classroomId) {
        //@formatter:off
        return of(Kid.class).set(field(Kid.class, "parentId"), parent)
                            .set(field(Kid.class, "classroomId"), classroomId)
                            .create();
        //@formatter:on
    }

    @Test
    void allowsAdminToUpdateAnyKid() {
        authenticateAs(randomUUID(), "admin");
        final UUID    parent    = aParentWithId(randomUUID());
        final UUID classroom = aClassroomWithTutor(randomUUID());
        final Kid       kid       = aKid(parent, classroom);
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, parent, classroom));
    }

    @Test
    void rejectsParentUpdatingAnotherParentsKid() {
        authenticateAs(randomUUID(), "parent");
        final UUID    parent    = aParentWithId(randomUUID());
        final UUID classroom = aClassroomWithTutor(randomUUID());
        final Kid       kid       = aKid(parent, classroom);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, parent, classroom));
    }

    @Test
    void allowsTutorToUpdateFieldsOfAKidInTheirClassroom() {
        final UUID      tutorId   = randomUUID();
        final UUID classroom = aClassroomWithTutor(tutorId);
        final UUID    parent    = aParentWithId(randomUUID());
        final Kid       kid       = aKid(parent, classroom);
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, parent, classroom));
    }

    @Test
    void rejectsNonTutorTeacherOfTheClassroomUpdatingAKidsFields() {
        authenticateAs(randomUUID(), "teacher");
        final UUID    parent    = aParentWithId(randomUUID());
        final UUID classroom = aClassroomWithTutor(randomUUID());
        final Kid       kid       = aKid(parent, classroom);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, parent, classroom));
    }

    @Test
    void rejectsUpdatingAKidWithNoClassroomAssignedByATeacher() {
        authenticateAs(randomUUID(), "teacher");
        final UUID parent = aParentWithId(randomUUID());
        final Kid    kid    = aKid(parent, null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, parent, null));
    }

    @Test
    void allowsTutorToUpdateFieldsOfAKidWithNoParentAssigned() {
        final UUID      tutorId   = randomUUID();
        final UUID classroom = aClassroomWithTutor(tutorId);
        final Kid       kid       = aKid(null, classroom);
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, null, classroom));
    }

    @Test
    void rejectsUnauthenticatedUpdate() {
        SecurityContextHolder.clearContext();
        final UUID    parent    = aParentWithId(randomUUID());
        final UUID classroom = aClassroomWithTutor(randomUUID());
        final Kid       kid       = aKid(parent, classroom);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, parent, classroom));
    }

    @Test
    void rejectsParentRebindingTheirOwnKidToADifferentParent() {
        final UUID   parentId  = randomUUID();
        final UUID newParent = aParentWithId(randomUUID());
        final Kid    kid       = aKid(aParentWithId(parentId), null);
        authenticateAs(parentId, "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, newParent, null));
    }

    @Test
    void allowsAdminToRebindAKidToADifferentParent() {
        authenticateAs(randomUUID(), "admin");
        final UUID newParent = aParentWithId(randomUUID());
        final Kid    kid       = aKid(aParentWithId(randomUUID()), null);
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, newParent, null));
    }

    @Test
    void allowsTargetClassroomsTutorToEnrollAKid() {
        final UUID      tutorId      = randomUUID();
        final UUID    parent       = aParentWithId(randomUUID());
        final UUID newClassroom = aClassroomWithTutor(tutorId);
        final Kid kid = aKid(parent, null);
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, parent, newClassroom));
    }

    @Test
    void rejectsEnrollingAKidIntoAClassroomTheActingTeacherDoesNotTutor() {
        authenticateAs(randomUUID(), "teacher");
        final UUID    parent       = aParentWithId(randomUUID());
        final UUID newClassroom = aClassroomWithTutor(randomUUID());
        final Kid       kid          = aKid(parent, null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, parent, newClassroom));
    }

    @Test
    void rejectsParentEnrollingTheirOwnKidIntoAClassroom() {
        final UUID parentId = randomUUID();
        authenticateAs(parentId, "parent");
        final UUID    parent       = aParentWithId(parentId);
        final UUID newClassroom = aClassroomWithTutor(randomUUID());
        final Kid       kid          = aKid(parent, null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, parent, newClassroom));
    }

    @Test
    void allowsAdminToDeleteAnyKid() {
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeDelete(
                aKid(aParentWithId(randomUUID()), aClassroomWithTutor(randomUUID()))));
    }

    @Test
    void allowsParentToDeleteTheirOwnKid() {
        final UUID parentId = randomUUID();
        authenticateAs(parentId, "parent");
        final Kid kid = aKid(aParentWithId(parentId), aClassroomWithTutor(randomUUID()));
        assertDoesNotThrow(() -> this.policy.authorizeDelete(kid));
    }

    @Test
    void rejectsParentDeletingAnotherParentsKid() {
        authenticateAs(randomUUID(), "parent");
        final Kid kid = aKid(aParentWithId(randomUUID()), aClassroomWithTutor(randomUUID()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(kid));
    }

    @Test
    void allowsTutorToDeleteAKidInTheirClassroom() {
        final UUID tutorId = randomUUID();
        authenticateAs(tutorId, "teacher");
        final Kid kid = aKid(aParentWithId(randomUUID()), aClassroomWithTutor(tutorId));
        assertDoesNotThrow(() -> this.policy.authorizeDelete(kid));
    }

    @Test
    void rejectsNonTutorTeacherOfTheClassroomDeletingAKid() {
        authenticateAs(randomUUID(), "teacher");
        final Kid kid = aKid(aParentWithId(randomUUID()), aClassroomWithTutor(randomUUID()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(kid));
    }

    @Test
    void rejectsDeletingAKidWithNoClassroomAssignedByATeacher() {
        authenticateAs(randomUUID(), "teacher");
        final Kid kid = aKid(aParentWithId(randomUUID()), null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(kid));
    }

    @Test
    void rejectsDeletingAKidWithNoParentAssignedByAParent() {
        authenticateAs(randomUUID(), "parent");
        final Kid kid = aKid(null, aClassroomWithTutor(randomUUID()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(kid));
    }

    @Test
    void rejectsDeletingAKidInAClassroomWithNoTutorAssigned() {
        authenticateAs(randomUUID(), "teacher");
        //@formatter:off
        final UUID      classroom = aClassroomWithTutor(null);
        //@formatter:on
        final Kid kid = aKid(aParentWithId(randomUUID()), classroom);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(kid));
    }

    @Test
    void rejectsUnauthenticatedDelete() {
        SecurityContextHolder.clearContext();
        final Kid kid = aKid(aParentWithId(randomUUID()), aClassroomWithTutor(randomUUID()));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(kid));
    }

    @Test
    void allowsAdminToBindAnyKidToAnyParent() {
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeBinding(aKidCreatedBy(randomUUID()), randomUUID()));
    }

    private static Kid aKidCreatedBy(final UUID creatorId) {
        final Kid kid = new Kid();
        ReflectionTestUtils.setField(kid, "id", randomUUID());
        ReflectionTestUtils.setField(kid, "createdBy", creatorId.toString());
        return kid;
    }

    @Test
    void allowsAParentToBindToThemselvesAKidTheyCreated() {
        final UUID id = randomUUID();
        authenticateAs(id, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeBinding(aKidCreatedBy(id), id));
    }

    @Test
    void rejectsAParentBindingToThemselvesAKidCreatedBySomeoneElse() {
        final UUID id = randomUUID();
        authenticateAs(id, "parent");
        final Kid kid = aKidCreatedBy(randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeBinding(kid, id));
    }

    @Test
    void rejectsAParentBindingAKidTheyCreatedToAnotherParent() {
        final UUID id = randomUUID();
        authenticateAs(id, "parent");
        final Kid  kid   = aKidCreatedBy(id);
        final UUID other = randomUUID();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeBinding(kid, other));
    }

    @Test
    void rejectsATeacherBindingAKidToAParent() {
        final UUID id = randomUUID();
        authenticateAs(id, "teacher");
        final Kid kid = aKidCreatedBy(id);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeBinding(kid, id));
    }

    @Test
    void allowsAnAdminOrTheTutorToChangeARoster() {
        final UUID tutorId   = randomUUID();
        final UUID classroom = aClassroomWithTutor(tutorId);
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeRosterChange(classroom));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeRosterChange(classroom));
    }

    @Test
    void rejectsAnyoneElseChangingARoster() {
        authenticateAs(randomUUID(), "teacher");
        final UUID classroom = aClassroomWithTutor(randomUUID());
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeRosterChange(classroom));
    }

    @Test
    void allowsAnAdminOrATeacherOfTheClassroomToListItsKids() {
        final UUID teacherId = randomUUID();
        final UUID classroom = randomUUID();
        when(this.classroomDirectory.isTaughtOrTutoredBy(classroom, teacherId)).thenReturn(true);
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeClassroomListing(classroom));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeClassroomListing(classroom));
    }

    @Test
    void rejectsAnyoneElseListingAClassroomsKids() {
        final UUID classroom = randomUUID();
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeClassroomListing(classroom));
        authenticateAs(randomUUID(), "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeClassroomListing(classroom));
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeClassroomListing(classroom));
    }

    @Test
    void aKidIsReadByAnAdminTheirParentOrATeacherOfTheirClassroom() {
        final UUID parentId  = randomUUID();
        final UUID teacherId = randomUUID();
        final UUID classroom = randomUUID();
        final Kid  kid       = aKid(parentId, classroom);
        when(this.classroomDirectory.isTaughtOrTutoredBy(classroom, teacherId)).thenReturn(true);
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeRead(kid));
        authenticateAs(teacherId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeRead(kid));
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
    void onlyThatParentOrAnAdminListsAParentsKids() {
        final UUID parentId = randomUUID();
        authenticateAs(randomUUID(), "parent");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeParentListing(parentId));
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeParentListing(parentId));
        authenticateAs(randomUUID(), "admin");
        assertDoesNotThrow(() -> this.policy.authorizeParentListing(parentId));
    }

    @Test
    void theSchoolsDirectorSeesAndEnrolsPupils() {
        final UUID directorId = randomUUID();
        final UUID classroom  = randomUUID();
        final Kid  kid        = aKid(randomUUID(), classroom);
        when(this.classroomDirectory.isDirectedBy(classroom, directorId)).thenReturn(true);
        authenticateAs(directorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeRead(kid));
        assertDoesNotThrow(() -> this.policy.authorizeClassroomListing(classroom));
        assertDoesNotThrow(() -> this.policy.authorizeRosterChange(classroom));
    }

    @Test
    void theSchoolsDirectorDoesNotEditOrDeletePupils() {
        final UUID directorId = randomUUID();
        final UUID classroom  = randomUUID();
        final UUID parentId   = randomUUID();
        final Kid  kid        = aKid(parentId, classroom);
        lenient().when(this.classroomDirectory.isDirectedBy(classroom, directorId)).thenReturn(true);
        authenticateAs(directorId, "teacher");
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, parentId, classroom));
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeDelete(kid));
    }

}
