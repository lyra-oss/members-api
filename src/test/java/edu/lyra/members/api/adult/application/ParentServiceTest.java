package edu.lyra.members.api.adult.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import edu.lyra.members.api.adult.domain.Adult;
import edu.lyra.members.api.adult.domain.AdultRepository;
import edu.lyra.members.api.adult.exceptions.AlreadyRegisteredException;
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
import org.springframework.security.core.context.SecurityContextHolder;

import static edu.lyra.members.api.config.security.TestAuthentication.authenticateAs;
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

    private final AdultMapper mapper = Mappers.getMapper(AdultMapper.class);

    @Mock
    private AdultRepository adultRepository;

    private ParentPolicy policy;

    private ParentService service;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @BeforeEach
    void setUp() {
        this.policy  = mock(ParentPolicy.class);
        this.service = new ParentService(this.adultRepository, this.mapper, this.policy);
    }

    @Test
    void findByIdReturnsEmptyWhenTheParentDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findByIdAndParentTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.findById(id));
    }

    @Test
    void findByIdReturnsTheViewWhenTheParentExists() {
        final UUID   id     = UUID.randomUUID();
        final Adult parent = aParent();
        when(this.adultRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(parent));
        assertEquals("Esteban", this.service.findById(id).orElseThrow().name());
    }

    private static Adult aParent() {
        return Adult.builder().id(UUID.randomUUID()).name("Esteban").surname("Cristóbal")
                     .mail("esteban.cristobal@example.com").parent(true).build();
    }

    @Test
    void findAllReturnsAPageOfParents() {
        final Pageable pageable = PageRequest.of(0, 20);
        when(this.adultRepository.findParents(pageable)).thenReturn(new PageImpl<>(List.of(aParent())));
        assertEquals("Esteban", this.service.findAll(pageable).getContent().getFirst().name());
    }

    @Test
    void registerUsesTheExistingAdultWhenTheAuthenticatedSubjectIsAlreadyRegistered() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        final Adult existingAdult = Adult.builder().id(subject).name("Already").surname("Registered")
                                            .mail("already.registered@example.com").build();
        when(this.adultRepository.findById(subject)).thenReturn(Optional.of(existingAdult));
        when(this.adultRepository.save(any(Adult.class))).thenAnswer(inv -> inv.getArgument(0));
        final RegisterAdultCommand command = new RegisterAdultCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com");
        final AdultView view = this.service.register(command);
        assertEquals("Already", view.name());
        assertEquals("Registered", view.surname());
    }

    @Test
    void registerBuildsANewAdultUnderTheSubjectWhenNonePreviouslyExisted() {
        final UUID subject = UUID.randomUUID();
        authenticateAs(subject);
        when(this.adultRepository.findById(subject)).thenReturn(Optional.empty());
        when(this.adultRepository.save(any(Adult.class))).thenAnswer(inv -> inv.getArgument(0));
        final RegisterAdultCommand command = new RegisterAdultCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com");
        final AdultView view = this.service.register(command);
        assertEquals("Esteban", view.name());
        final ArgumentCaptor<Adult> saved = ArgumentCaptor.forClass(Adult.class);
        verify(this.adultRepository).save(saved.capture());
        assertEquals(subject, saved.getValue().getId());
        assertTrue(saved.getValue().isParent());
    }

    @Test
    void updateAuthorizesBeforeSaving() {
        final UUID   id     = UUID.randomUUID();
        final Adult parent = aParent();
        when(this.adultRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(parent));
        when(this.adultRepository.save(parent)).thenReturn(parent);
        final AdultView view =
                this.service.update(id, new UpdateAdultCommand(null, "New surname", null)).orElseThrow();
        verify(this.policy).authorizeUpdate(parent);
        assertEquals("New surname", view.surname());
    }

    @Test
    void updatePropagatesAnUnauthorizedRejectionWithoutSaving() {
        final UUID   id     = UUID.randomUUID();
        final Adult parent = aParent();
        when(this.adultRepository.findByIdAndParentTrue(id)).thenReturn(Optional.of(parent));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeUpdate(parent);
        final UpdateAdultCommand command = new UpdateAdultCommand(null, "New surname", null);
        assertThrows(AccessDeniedException.class, () -> this.service.update(id, command));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void deleteReturnsFalseWhenTheParentDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findParentForUpdate(id)).thenReturn(Optional.empty());
        assertFalse(this.service.delete(id));
    }

    @Test
    void deleteAuthorizesAndOnlyRemovesTheParentRole() {
        final Adult parent = aParent();
        parent.setTeacher(true);
        when(this.adultRepository.findParentForUpdate(parent.getId())).thenReturn(Optional.of(parent));
        assertTrue(this.service.delete(parent.getId()));
        verify(this.policy).authorizeDelete(parent);
        verify(this.adultRepository).save(parent);
        verify(this.adultRepository, never()).delete(any());
        assertFalse(parent.isParent());
        assertTrue(parent.isTeacher());
    }

    @Test
    void registerFailsWhenTheSubjectIsAlreadyAParent() {
        final Adult parent = aParent();
        authenticateAs(parent.getId());
        when(this.adultRepository.findById(parent.getId())).thenReturn(Optional.of(parent));
        final RegisterAdultCommand command = new RegisterAdultCommand("Esteban", "Cristóbal", "esteban.cristobal@example.com");
        assertThrows(AlreadyRegisteredException.class, () -> this.service.register(command));
        verify(this.adultRepository, never()).save(any());
    }

    @Test
    void deletePropagatesAnUnauthorizedRejectionWithoutDeleting() {
        final UUID   id     = UUID.randomUUID();
        final Adult parent = aParent();
        when(this.adultRepository.findParentForUpdate(id)).thenReturn(Optional.of(parent));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeDelete(parent);
        assertThrows(AccessDeniedException.class, () -> this.service.delete(id));
        verify(this.adultRepository, never()).save(any());
        assertTrue(parent.isParent());
    }

    @Test
    void updateReturnsEmptyWhenTheParentDoesNotExist() {
        final UUID id = UUID.randomUUID();
        when(this.adultRepository.findByIdAndParentTrue(id)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), this.service.update(id, new UpdateAdultCommand(null, "New surname", null)));
    }

    @Test
    void readingAndListingAreRefusedWhenThePolicySaysSo() {
        final Adult parent = aParent();
        when(this.adultRepository.findByIdAndParentTrue(parent.getId())).thenReturn(Optional.of(parent));
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeRead(parent);
        doThrow(new AccessDeniedException("nope")).when(this.policy).authorizeListing();
        final UUID     id       = parent.getId();
        final Pageable pageable = PageRequest.of(0, 20);
        assertThrows(AccessDeniedException.class, () -> this.service.findById(id));
        assertThrows(AccessDeniedException.class, () -> this.service.findAll(pageable));
        verify(this.adultRepository, never()).findParents(pageable);
    }

}
