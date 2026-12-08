package edu.lyra.members.api.person.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.person.domain.Person;
import edu.lyra.members.api.person.domain.PersonRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParentServiceTest {

    private final PersonMapper mapper = Mappers.getMapper(PersonMapper.class);

    @Mock
    private PersonRepository personRepository;

    private ParentPolicy policy;

    private ParentService service;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @BeforeEach
    void setUp() {
        this.policy  = mock(ParentPolicy.class);
        this.service = new ParentService(this.personRepository, this.mapper, this.policy);
    }

    @Test
    void findByIdReturnsEmptyWhenTheParentDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndParentTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findById(id));
    }

    @Test
    void findByIdReturnsTheModelWhenTheParentExists() {
        final UUID   id     = UUID.randomUUID();
        final Person parent = aParent();
        when(this.personRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(parent));
        assertEquals("Esteban", this.service.findById(id).orElseThrow().name());
    }

    private static Person aParent() {
        return Person.builder().id(UUID.randomUUID()).name("Esteban").surname("Cristóbal")
                     .mail("esteban.cristobal@example.com").parent(true).build();
    }

    @Test
    void findAllReturnsAPageOfParents() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.personRepository.findParents(pageable)).thenReturn(new PageImpl<>(List.of(aParent())));
        assertEquals("Esteban", this.service.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void createUsesTheExistingPersonWhenTheAuthenticatedSubjectIsAlreadyRegistered() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        final Person existingPerson = Person.builder().id(subject).name("Already").surname("Registered")
                                            .mail("already.registered@example.com").build();
        when(this.personRepository.findById(subject)).thenReturn(Optional.of(existingPerson));
        when(this.personRepository.save(any(Person.class))).thenAnswer(inv -> inv.getArgument(0));
        final RegisterPersonCommand command = new RegisterPersonCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com");
        final PersonView model = this.service.register(command);
        assertEquals("Already", model.name());
        assertEquals("Registered", model.surname());
    }

    private static void authenticateAs(final UUID id) {
        final Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject(id.toString()).build();
        final Authentication authentication = new JwtAuthenticationToken(jwt, List.of());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    void createBuildsANewPersonUnderTheSubjectWhenNonePreviouslyExisted() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        when(this.personRepository.findById(subject)).thenReturn(Optional.empty());
        when(this.personRepository.save(any(Person.class))).thenAnswer(inv -> inv.getArgument(0));
        final RegisterPersonCommand command = new RegisterPersonCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com");
        final PersonView model = this.service.register(command);
        assertEquals("Esteban", model.name());
        final ArgumentCaptor<Person> saved = ArgumentCaptor.forClass(Person.class);
        verify(this.personRepository).save(saved.capture());
        assertEquals(subject, saved.getValue().getId());
        assertTrue(saved.getValue().isParent());
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final UUID   id     = UUID.randomUUID();
        final Person parent = aParent();
        when(this.personRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(parent));
        when(this.personRepository.save(parent)).thenReturn(parent);
        final PersonView model =
                this.service.update(id, new UpdatePersonCommand(null, "New surname", null)).orElseThrow();
        verify(this.policy).authorizeUpdate(parent);
        assertEquals("New surname", model.surname());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final UUID   id     = UUID.randomUUID();
        final Person parent = aParent();
        when(this.personRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(parent));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(parent);
        final UpdatePersonCommand command = new UpdatePersonCommand(null, "New surname", null);
        assertThrows(AccessDeniedException.class, () -> this.service.update(id, command));
        verify(this.personRepository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheParentDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndParentTrue(id)).thenReturn(Optional.empty());
        assertFalse(this.service.delete(id));
    }

    @Test
    void deleteAuthorizesAndOnlyRemovesTheParentRole() {
        final Person parent = aParent();
        parent.setTeacher(true);
        when(this.personRepository.findByIdAndParentTrue(parent.getId())).thenReturn(Optional.of(parent));
        assertTrue(this.service.delete(parent.getId()));
        verify(this.policy).authorizeDelete(parent);
        verify(this.personRepository).save(parent);
        verify(this.personRepository, never()).delete(any());
        assertFalse(parent.isParent());
        assertTrue(parent.isTeacher());
    }

    @Test
    void createFailsWhenTheSubjectIsAlreadyAParent() {
        final Person parent = aParent();
        authenticateAs(parent.getId());
        when(this.personRepository.findById(parent.getId())).thenReturn(Optional.of(parent));
        final RegisterPersonCommand command = new RegisterPersonCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com");
        assertThrows(DuplicateKeyException.class, () -> this.service.register(command));
        verify(this.personRepository, never()).save(any());
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final UUID   id     = UUID.randomUUID();
        final Person parent = aParent();
        when(this.personRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(parent));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(parent);
        assertThrows(AccessDeniedException.class, () -> this.service.delete(id));
        verify(this.personRepository, never()).save(any());
        assertTrue(parent.isParent());
    }

    @Test
    void updateReturnsEmptyWhenTheParentDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.personRepository.findByIdAndParentTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.update(id, new UpdatePersonCommand(null, "New surname", null)));
    }

    @Test
    void readingAndListingAreRefusedWhenThePolicySaysSo() {
        final Person parent = aParent();
        when(this.personRepository.findByIdAndParentTrue(parent.getId())).thenReturn(Optional.of(parent));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeRead(parent);
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeListing();
        final UUID     id       = parent.getId();
        final Pageable pageable = PageRequest.of(0, 20);
        assertThrows(AccessDeniedException.class, () -> this.service.findById(id));
        assertThrows(AccessDeniedException.class, () -> this.service.findAll(pageable));
        verify(this.personRepository, never()).findParents(pageable);
    }

}
