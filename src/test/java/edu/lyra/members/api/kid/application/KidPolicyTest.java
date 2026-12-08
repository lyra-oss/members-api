package edu.lyra.members.api.kid.application;

import java.util.List;
import java.util.UUID;

import edu.lyra.members.api.classroom.domain.Classroom;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.person.domain.PersonRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static java.util.Arrays.stream;
import static java.util.UUID.randomUUID;

import static org.instancio.Instancio.of;
import static org.instancio.Select.field;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KidPolicyTest {

    @Mock
    private PersonRepository personRepository;

    private KidPolicy policy;

    @BeforeEach
    void setUp() {
        this.policy = new KidPolicy(this.personRepository);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authorizeCreateAllowsASubjectThatIsAParent() {
        final UUID subject = randomUUID();
        when(this.personRepository.existsByIdAndParentTrue(subject)).thenReturn(true);
        assertDoesNotThrow(() -> this.policy.authorizeCreate(subject));
    }

    private static UUID aParentWithId(final UUID id) {
        return id;
    }

    @Test
    void authorizeCreateRejectsASubjectThatIsNotARegisteredParent() {
        final UUID subject = randomUUID();
        when(this.personRepository.existsByIdAndParentTrue(subject)).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeCreate(subject));
    }

    @Test
    void allowsParentToUpdateOwnKidsFields() {
        final UUID   parentId = randomUUID();
        final UUID parent   = aParentWithId(parentId);
        final Classroom classroom = aClassroomWithTutor(randomUUID());
        final Kid       kid       = aKid(parent, classroom);
        authenticateAs(parentId, "parent");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, parent, classroom));
    }

    private static Classroom aClassroomWithTutor(final UUID tutorId) {
        //@formatter:off
        return of(Classroom.class).set(field(Classroom.class, "tutorId"), tutorId)
                                  .ignore(field(Classroom.class, "teacherIds"))
                                  .create();
        //@formatter:on
    }

    private static Kid aKid(final UUID parent, final Classroom classroom) {
        //@formatter:off
        return of(Kid.class).set(field(Kid.class, "parentId"), parent)
                            .set(field(Kid.class, "classroom"), classroom)
                            .create();
        //@formatter:on
    }

    private static void authenticateAs(final UUID id, final String... roles) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject(id.toString()).build();
        final List<SimpleGrantedAuthority> authorities =
                stream(roles).map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList();
        final Authentication authentication = new JwtAuthenticationToken(jwt, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    void allowsAdminToUpdateAnyKid() {
        authenticateAs(randomUUID(), "admin");
        final UUID    parent    = aParentWithId(randomUUID());
        final Classroom classroom = aClassroomWithTutor(randomUUID());
        final Kid       kid       = aKid(parent, classroom);
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, parent, classroom));
    }

    @Test
    void rejectsParentUpdatingAnotherParentsKid() {
        authenticateAs(randomUUID(), "parent");
        final UUID    parent    = aParentWithId(randomUUID());
        final Classroom classroom = aClassroomWithTutor(randomUUID());
        final Kid       kid       = aKid(parent, classroom);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, parent, classroom));
    }

    @Test
    void allowsTutorToUpdateFieldsOfAKidInTheirClassroom() {
        final UUID      tutorId   = randomUUID();
        final Classroom classroom = aClassroomWithTutor(tutorId);
        final UUID    parent    = aParentWithId(randomUUID());
        final Kid       kid       = aKid(parent, classroom);
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, parent, classroom));
    }

    @Test
    void rejectsNonTutorTeacherOfTheClassroomUpdatingAKidsFields() {
        authenticateAs(randomUUID(), "teacher");
        final UUID    parent    = aParentWithId(randomUUID());
        final Classroom classroom = aClassroomWithTutor(randomUUID());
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
        final Classroom classroom = aClassroomWithTutor(tutorId);
        final Kid       kid       = aKid(null, classroom);
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, null, classroom));
    }

    @Test
    void rejectsUnauthenticatedUpdate() {
        SecurityContextHolder.clearContext();
        final UUID    parent    = aParentWithId(randomUUID());
        final Classroom classroom = aClassroomWithTutor(randomUUID());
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
        final Classroom newClassroom = aClassroomWithTutor(tutorId);
        final Kid kid = aKid(parent, null);
        authenticateAs(tutorId, "teacher");
        assertDoesNotThrow(() -> this.policy.authorizeUpdate(kid, parent, newClassroom));
    }

    @Test
    void rejectsEnrollingAKidIntoAClassroomTheActingTeacherDoesNotTutor() {
        authenticateAs(randomUUID(), "teacher");
        final UUID    parent       = aParentWithId(randomUUID());
        final Classroom newClassroom = aClassroomWithTutor(randomUUID());
        final Kid       kid          = aKid(parent, null);
        assertThrows(AccessDeniedException.class, () -> this.policy.authorizeUpdate(kid, parent, newClassroom));
    }

    @Test
    void rejectsParentEnrollingTheirOwnKidIntoAClassroom() {
        final UUID parentId = randomUUID();
        authenticateAs(parentId, "parent");
        final UUID    parent       = aParentWithId(parentId);
        final Classroom newClassroom = aClassroomWithTutor(randomUUID());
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
        final Classroom classroom = of(Classroom.class).set(field(Classroom.class, "tutorId"), (UUID) null)
                                                       .ignore(field(Classroom.class, "teacherIds"))
                                                       .create();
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

}
