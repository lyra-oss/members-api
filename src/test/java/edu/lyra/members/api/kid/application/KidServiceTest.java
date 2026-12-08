package edu.lyra.members.api.kid.application;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import edu.lyra.members.api.exceptions.UnresolvableReferenceException;
import edu.lyra.members.api.kid.domain.Kid;
import edu.lyra.members.api.kid.domain.KidRepository;
import edu.lyra.members.api.person.PersonDirectory;
import edu.lyra.members.api.school.ClassroomDirectory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KidServiceTest {

    private final KidMapper mapper = Mappers.getMapper(KidMapper.class);

    @Mock
    private KidRepository kidRepository;
    @Mock
    private PersonDirectory personDirectory;
    @Mock
    private ClassroomDirectory classroomDirectory;

    private KidPolicy policy;


    private KidService service;

    @BeforeEach
    void setUp() {
        this.policy = mock(KidPolicy.class);
        this.service = new KidService(this.kidRepository, this.personDirectory, this.classroomDirectory, this.mapper,
                                      this.policy);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void findByIdReturnsEmptyWhenTheKidDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findById(id));
    }

    @Test
    void findByIdReturnsTheModelWhenTheKidExists() {
        final UUID id  = UUID.randomUUID();
        final Kid  kid = aKid();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        assertEquals("Alicia", this.service.findById(id).orElseThrow().name());
    }

    private static Kid aKid() {
        final Kid kid = new Kid();
        kid.setName("Alicia");
        kid.setSurname("Cristóbal");
        kid.setBirthdate(LocalDate.of(2019, 12, 12));
        ReflectionTestUtils.setField(kid, "id", UUID.randomUUID());
        return kid;
    }

    @Test
    void createAssignsTheAuthenticatedParent() {
        final UUID   subject = UUID.randomUUID();
        final UUID parent  = aParent(subject);
        authenticateAs(subject);
        when(this.kidRepository.save(any(Kid.class))).thenAnswer(inv -> inv.getArgument(0));
        final CreateKidCommand command = new CreateKidCommand("Alicia", "Cristóbal", LocalDate.of(2019, 12, 12));
        final KidView model = this.service.create(command);
        assertEquals("Alicia", model.name());
        final ArgumentCaptor<Kid> saved = ArgumentCaptor.forClass(Kid.class);
        verify(this.kidRepository).save(saved.capture());
        verify(this.policy).authorizeCreate(subject);
        assertEquals(parent, saved.getValue().getParentId());
    }

    private static UUID aParent(final UUID id) {
        return id;
    }

    private static void authenticateAs(final UUID id, final String... roles) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject(id.toString()).build();
        final Authentication authentication = new JwtAuthenticationToken(
                jwt, Stream.of(roles).map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    void createRejectsWhenTheAuthenticatedSubjectIsNotARegisteredParent() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        doThrow(new AccessDeniedException("Authenticated user cannot register this kid")).when(this.policy)
                .authorizeCreate(subject);
        final CreateKidCommand command = new CreateKidCommand("Alicia", "Cristóbal", LocalDate.of(2019, 12, 12));
        assertThrows(AccessDeniedException.class, () -> this.service.create(command));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void findAllReturnsEveryKidToAnAdmin() {
        final Pageable pageable = PageRequest.of(0, 20);
        authenticateAs(UUID.randomUUID(), "admin");
        when(this.kidRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(aKid())));
        assertEquals("Alicia", this.service.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void findAllReturnsAParentTheirOwnKidsOnlyEvenIfTheyAlsoTeach() {
        final UUID     parentId = UUID.randomUUID();
        final Pageable pageable = PageRequest.of(0, 20);
        authenticateAs(parentId, "parent", "teacher");
        when(this.kidRepository.findByParentIdOrderByNameAsc(parentId, pageable))
                .thenReturn(new PageImpl<>(List.of(aKid())));
        assertEquals("Alicia", this.service.findAll(pageable).getContent().getFirst().name());
        verify(this.kidRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void findAllReturnsNothingToAnyoneElse() {
        final Pageable pageable = PageRequest.of(0, 20);
        assertTrue(this.service.findAll(pageable).isEmpty());
        authenticateAs(UUID.randomUUID(), "teacher");
        assertTrue(this.service.findAll(pageable).isEmpty());
        verifyNoInteractions(this.kidRepository);
    }

    @Test
    void findByClassroomReturnsEmptyWhenTheSchoolHasNoSuchClassroom() {
        final UUID schoolId    = UUID.randomUUID();
        final UUID classroomId = UUID.randomUUID();
        when(this.classroomDirectory.belongsTo(classroomId, schoolId)).thenReturn(false);
        assertEquals(Optional.empty(), this.service.findByClassroom(schoolId, classroomId, PageRequest.of(0, 20)));
        verifyNoInteractions(this.policy);
    }

    @Test
    void findByClassroomAuthorizesBeforeListing() {
        final UUID     schoolId    = UUID.randomUUID();
        final UUID     classroomId = UUID.randomUUID();
        final Pageable pageable    = PageRequest.of(0, 20);
        when(this.classroomDirectory.belongsTo(classroomId, schoolId)).thenReturn(true);
        when(this.kidRepository.findByClassroomIdOrderByNameAsc(classroomId, pageable))
                .thenReturn(new PageImpl<>(List.of(aKid())));
        assertEquals("Alicia", this.service.findByClassroom(schoolId, classroomId, pageable).orElseThrow()
                                           .getContent().getFirst().name());
        verify(this.policy).authorizeClassroomListing(classroomId);
    }

    @Test
    void updateAuthorizesAgainstTheUnchangedParentAndClassroomForAPlainFieldUpdate() {
        final UUID   id     = UUID.randomUUID();
        final Kid    kid    = aKid();
        final UUID parent = aParent(UUID.randomUUID());
        kid.setParentId(parent);
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.kidRepository.save(kid)).thenReturn(kid);
        final UpdateKidCommand command = new UpdateKidCommand(null, "New surname", null, null, null);
        final KidView model = this.service.update(id, command).orElseThrow();
        verify(this.policy).authorizeUpdate(kid, parent, null);
        assertEquals("New surname", model.surname());
    }

    @Test
    void updateKeepsTheExistingClassroomWhenTheRequestDoesNotChangeIt() {
        final UUID      id        = UUID.randomUUID();
        final Kid       kid       = aKid();
        final UUID classroom = aClassroom();
        kid.setClassroomId(classroom);
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.kidRepository.save(kid)).thenReturn(kid);
        final UpdateKidCommand command = new UpdateKidCommand(null, "New surname", null, null, null);
        this.service.update(id, command);
        verify(this.policy).authorizeUpdate(kid, null, classroom);
        assertEquals(classroom, kid.getClassroomId());
    }

    private static UUID aClassroom() {
        return UUID.randomUUID();
    }

    @Test
    void updateReturnsEmptyWhenTheKidDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(),
                     this.service.update(id, new UpdateKidCommand(null, "New surname", null, null, null)));
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final UUID id  = UUID.randomUUID();
        final Kid  kid = aKid();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(kid, null, null);
        final UpdateKidCommand command = new UpdateKidCommand(null, "New surname", null, null, null);
        assertThrows(AccessDeniedException.class, () -> this.service.update(id, command));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void updateResolvesAndAppliesANewParent() {
        final UUID   id        = UUID.randomUUID();
        final Kid    kid       = aKid();
        final UUID newParent = aParent(UUID.randomUUID());
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.personDirectory.lockIfParent(newParent)).thenReturn(true);
        when(this.kidRepository.save(kid)).thenReturn(kid);
        final UpdateKidCommand command = new UpdateKidCommand(null, null, null, newParent, null);
        this.service.update(id, command);
        verify(this.policy).authorizeUpdate(kid, newParent, null);
        assertEquals(newParent, kid.getParentId());
    }

    @Test
    void updateFailsWithAnUnresolvableReferenceWhenTheNewParentDoesNotExist() {
        final UUID id            = UUID.randomUUID();
        final Kid  kid           = aKid();
        final UUID unknownParent = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.personDirectory.lockIfParent(unknownParent)).thenReturn(false);
        final UpdateKidCommand command = new UpdateKidCommand(null, null, null, unknownParent, null);
        assertThrows(UnresolvableReferenceException.class, () -> this.service.update(id, command));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void updateResolvesAndAppliesANewClassroom() {
        final UUID      id           = UUID.randomUUID();
        final Kid       kid          = aKid();
        final UUID newClassroom = aClassroom();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.classroomDirectory.lockIfExists(newClassroom)).thenReturn(true);
        when(this.kidRepository.save(kid)).thenReturn(kid);
        final UpdateKidCommand command = new UpdateKidCommand(null, null, null, null, newClassroom);
        this.service.update(id, command);
        verify(this.policy).authorizeUpdate(kid, null, newClassroom);
        assertEquals(newClassroom, kid.getClassroomId());
    }

    @Test
    void updateFailsWithAnUnresolvableReferenceWhenTheNewClassroomDoesNotExist() {
        final UUID id               = UUID.randomUUID();
        final Kid  kid              = aKid();
        final UUID unknownClassroom = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        when(this.classroomDirectory.lockIfExists(unknownClassroom)).thenReturn(false);
        final UpdateKidCommand command = new UpdateKidCommand(null, null, null, null, unknownClassroom);
        assertThrows(UnresolvableReferenceException.class, () -> this.service.update(id, command));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheKidDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.kidRepository.findById(id)).thenReturn(Optional.empty());
        assertFalse(this.service.delete(id));
    }

    @Test
    void deleteAuthorizesBeforeDeleting() {
        final UUID id  = UUID.randomUUID();
        final Kid  kid = aKid();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        assertTrue(this.service.delete(id));
        verify(this.policy).authorizeDelete(kid);
        verify(this.kidRepository).delete(kid);
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final UUID id  = UUID.randomUUID();
        final Kid  kid = aKid();
        when(this.kidRepository.findById(id)).thenReturn(Optional.of(kid));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(kid);
        assertThrows(AccessDeniedException.class, () -> this.service.delete(id));
        verify(this.kidRepository, never()).delete(any());
    }

    @Test
    void findByParentReturnsEmptyWhenTheParentDoesNotExist() {
        final UUID parentId = UUID.randomUUID();
        when(this.personDirectory.isParent(parentId)).thenReturn(false);
        assertEquals(Optional.empty(), this.service.findByParent(parentId, PageRequest.of(0, 20)));
    }

    @Test
    void findByParentReturnsThePagedKids() {
        final UUID     parentId = UUID.randomUUID();
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.personDirectory.isParent(parentId)).thenReturn(true);
        when(this.kidRepository.findByParentIdOrderByNameAsc(parentId, pageable))
                .thenReturn(new PageImpl<>(List.of(aKid())));
        assertEquals("Alicia",
                     this.service.findByParent(parentId, pageable).orElseThrow().getContent().getFirst().name());
    }

    @Test
    void bindParentReturnsFalseWhenTheKidOrTheParentIsMissing() {
        final UUID parentId = UUID.randomUUID();
        final Kid  kid      = aKid();
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.empty()).thenReturn(Optional.of(kid));
        when(this.personDirectory.lockIfParent(parentId)).thenReturn(false);
        assertFalse(this.service.bindParent(parentId, kid.getId()));
        assertFalse(this.service.bindParent(parentId, kid.getId()));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void bindParentAuthorizesBeforeSaving() {
        final UUID parentId = UUID.randomUUID();
        final Kid  kid      = aKid();
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.of(kid));
        when(this.personDirectory.lockIfParent(parentId)).thenReturn(true);
        assertTrue(this.service.bindParent(parentId, kid.getId()));
        verify(this.policy).authorizeBinding(kid, parentId);
        verify(this.kidRepository).save(kid);
        assertEquals(parentId, kid.getParentId());
    }

    @Test
    void enrollReturnsFalseWhenTheKidOrTheClassroomIsMissing() {
        final UUID classroomId = UUID.randomUUID();
        final Kid  kid         = aKid();
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.empty()).thenReturn(Optional.of(kid));
        when(this.classroomDirectory.lockIfExists(classroomId)).thenReturn(false);
        assertFalse(this.service.enroll(classroomId, kid.getId()));
        assertFalse(this.service.enroll(classroomId, kid.getId()));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void enrollAuthorizesBeforeSaving() {
        final UUID classroomId = UUID.randomUUID();
        final Kid  kid         = aKid();
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.of(kid));
        when(this.classroomDirectory.lockIfExists(classroomId)).thenReturn(true);
        assertTrue(this.service.enroll(classroomId, kid.getId()));
        verify(this.policy).authorizeRosterChange(classroomId);
        verify(this.kidRepository).save(kid);
        assertEquals(classroomId, kid.getClassroomId());
    }

    @Test
    void unenrollReturnsFalseWhenTheKidIsNotInThatClassroom() {
        final Kid kid = aKid();
        kid.setClassroomId(UUID.randomUUID());
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.of(kid));
        assertFalse(this.service.unenroll(UUID.randomUUID(), kid.getId()));
        verify(this.kidRepository, never()).save(any());
    }

    @Test
    void unenrollAuthorizesBeforeTakingTheKidOut() {
        final UUID classroomId = UUID.randomUUID();
        final Kid  kid         = aKid();
        kid.setClassroomId(classroomId);
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.of(kid));
        assertTrue(this.service.unenroll(classroomId, kid.getId()));
        verify(this.policy).authorizeRosterChange(classroomId);
        verify(this.kidRepository).save(kid);
        assertNull(kid.getClassroomId());
    }

    @Test
    void readingIsRefusedWhenThePolicySaysSo() {
        final Kid  kid      = aKid();
        final UUID parentId = UUID.randomUUID();
        when(this.kidRepository.findById(kid.getId())).thenReturn(Optional.of(kid));
        when(this.personDirectory.isParent(parentId)).thenReturn(true);
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeRead(kid);
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeParentListing(parentId);
        final UUID     id       = kid.getId();
        final Pageable pageable = PageRequest.of(0, 20);
        assertThrows(AccessDeniedException.class, () -> this.service.findById(id));
        assertThrows(AccessDeniedException.class, () -> this.service.findByParent(parentId, pageable));
        verify(this.kidRepository, never()).findByParentIdOrderByNameAsc(parentId, pageable);
    }

}
